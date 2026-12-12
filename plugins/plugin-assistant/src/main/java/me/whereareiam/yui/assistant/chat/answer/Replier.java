package me.whereareiam.yui.assistant.chat.answer;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.exception.ParleyException;
import me.whereareiam.parley.model.answer.Reply;
import me.whereareiam.parley.model.chat.Attachment;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.assistant.agent.AgentRoster;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.behaviour.Instructions;
import me.whereareiam.yui.assistant.chat.Addressing;
import me.whereareiam.yui.assistant.chat.Limits;
import me.whereareiam.yui.assistant.chat.StaffButtons;
import me.whereareiam.yui.assistant.message.AssistantMessages;
import me.whereareiam.yui.assistant.message.GeneratedAssistantMessages;
import me.whereareiam.yui.assistant.model.config.agent.StaffEntry;
import me.whereareiam.yui.assistant.transcript.DiscordTranscript;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Finds the agent that answers a message and runs its answer off Discord's thread, posting it as a reply. The
 * limits come first; text files attached are read; Yui shows that she is typing until the answer is posted, however
 * long the model takes; an answer longer than a message is posted in several, and nobody is pinged by it. When no
 * model could answer, an addressed agent says so in the member's language, and a listening one stays silent.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class Replier {
	/**
	 * The longest text of one Discord message.
	 */
	static final int MESSAGE_LENGTH = 2000;

	private static final AssistantMessages MESSAGES = new GeneratedAssistantMessages();

	/**
	 * How often the typing indicator is sent again while an answer runs; Discord shows it for about ten seconds.
	 */
	static final long TYPING_SECONDS = 8;

	private final ExecutorService answers = Executors.newFixedThreadPool(4, runnable -> {
		Thread thread = new Thread(runnable, "yui-assistant-answers");
		thread.setDaemon(true);

		return thread;
	});
	private final ScheduledExecutorService typing = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "yui-assistant-typing");
		thread.setDaemon(true);

		return thread;
	});

	private final @NotNull TextService texts;
	private final @NotNull AgentRoster roster;
	private final @NotNull Addressing addressing;
	private final @NotNull Limits limits;
	private final @NotNull MessageFeatures features;
	private final @NotNull StaffButtons staff;

	/**
	 * Finds the agent that answers a message, if any, and answers it, off Discord's thread.
	 *
	 * @param message the message
	 * @param quiet   how quiet its channel was before it, or {@code null} when not known
	 */
	public void consider(@NotNull Message message, @Nullable Duration quiet) {
		answers.execute(() -> addressing.of(message, roster.agents(), quiet).ifPresent(address -> run(message, address, quiet)));
	}

	@PreDestroy
	void stop() {
		answers.shutdownNow();
		typing.shutdownNow();
	}

	private void run(Message message, Addressing.Address address, Duration quiet) {
		RunningAgent agent = address.getAgent();
		String member = message.getAuthor().getId();
		switch (limits.check(agent, member)) {
			case WAIT -> {
				return;
			}
			case TELL -> {
				if (!address.isListening()) send(message, List.of(texts.resolve(MESSAGES.spent(), message.getAuthor().getIdLong())), null);
				return;
			}
			case ANSWER -> {
				// The agent answers below.
			}
		}

		ScheduledFuture<?> typed = address.isListening()
				? null
				: typing.scheduleAtFixedRate(() -> message.getChannel().sendTyping().queue(), 0, TYPING_SECONDS, TimeUnit.SECONDS);
		try {
			BoundFeatures bound = features.of(agent, message, Addressing.heard(message, quiet));
			Reply reply = agent.agent(bound.getFeatures()).respond(exchange(message, address));
			String answer = reply.getText().strip();
			boolean silent = answer.isEmpty() || answer.equals(Instructions.SKIP);
			limits.spend(agent, member, reply.getUsage().total(), !silent);
			if (silent) return;

			send(message, parts(answer), buttons(agent, message, bound));
		} catch (ParleyException failure) {
			log.warn("[Assistant] {} could not answer: {}", agent.getName(), failure.getMessage());
			String unavailable = texts.resolve(MESSAGES.unavailable(), message.getAuthor().getIdLong());
			if (!address.isListening()) send(message, List.of(unavailable), null);
		} finally {
			if (typed != null) typed.cancel(false);
		}
	}

	private static Exchange exchange(Message message, Addressing.Address address) {
		List<Attachment> files = address.getAgent().getEntry().isReadFiles() ? AttachedFiles.read(message) : List.of();

		return new Exchange(message.getId(), address.getScope(), DiscordTranscript.speaker(message), message.getContentDisplay(), files);
	}

	// The staff buttons, when the agent offered staff help in this answer.
	private ActionRow buttons(RunningAgent agent, Message message, BoundFeatures bound) {
		StaffEntry entry = agent.getEntry().getStaff();
		Optional<String> offered = bound.getStaff() == null ? Optional.empty() : bound.getStaff().offered();
		if (entry == null || offered.isEmpty()) return null;

		return staff.row(message, entry.getRole(), offered.get());
	}

	private static void send(Message message, List<String> parts, @Nullable ActionRow buttons) {
		for (int index = 0; index < parts.size(); index++) {
			boolean last = index == parts.size() - 1;
			MessageCreateAction request = index == 0
					? message.reply(parts.get(index)).mentionRepliedUser(false)
					: message.getChannel().sendMessage(parts.get(index));
			request.setAllowedMentions(List.of());
			if (last && buttons != null) request.setComponents(buttons);
			request.queue();
		}
	}

	/**
	 * Splits a text into messages, at a line break where one is near the end of a message.
	 *
	 * @param text the text
	 * @return the messages, each at most {@link #MESSAGE_LENGTH} long
	 */
	static @NotNull List<String> parts(@NotNull String text) {
		List<String> parts = new ArrayList<>();
		String rest = text;
		while (rest.length() > MESSAGE_LENGTH) {
			int cut = rest.lastIndexOf('\n', MESSAGE_LENGTH);
			if (cut < MESSAGE_LENGTH / 2) cut = MESSAGE_LENGTH;

			parts.add(rest.substring(0, cut).strip());
			rest = rest.substring(cut).strip();
		}
		parts.add(rest);

		return parts;
	}
}
