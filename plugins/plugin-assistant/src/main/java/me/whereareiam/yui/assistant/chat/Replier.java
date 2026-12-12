package me.whereareiam.yui.assistant.chat;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.exception.ParleyException;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Reply;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.assistant.agent.AgentRoster;
import me.whereareiam.yui.assistant.agent.ParleyMapping;
import me.whereareiam.yui.assistant.message.AssistantMessages;
import me.whereareiam.yui.assistant.message.GeneratedAssistantMessages;
import me.whereareiam.yui.assistant.transcript.DiscordTranscript;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Finds the agent that answers a message and runs its answer off Discord's thread, posting it as a reply. An answer
 * longer than a message is posted in several; nobody is pinged by it. When no model could answer, an addressed agent
 * says so in the member's language, and a listening one stays silent.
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

	private final ExecutorService answers = Executors.newFixedThreadPool(4, runnable -> {
		Thread thread = new Thread(runnable, "yui-assistant-answers");
		thread.setDaemon(true);

		return thread;
	});

	private final @NotNull TextService texts;
	private final @NotNull AgentRoster roster;
	private final @NotNull Addressing addressing;

	/**
	 * Finds the agent that answers a message, if any, and answers it, off Discord's thread.
	 *
	 * @param message the message
	 * @param quiet   how quiet its channel was before it, or {@code null} when not known
	 */
	public void consider(@NotNull Message message, @Nullable Duration quiet) {
		answers.execute(() -> addressing.of(message, roster.agents(), quiet).ifPresent(address -> run(message, address)));
	}

	@PreDestroy
	void stop() {
		answers.shutdownNow();
	}

	private void run(Message message, Addressing.Address address) {
		if (!address.isListening()) message.getChannel().sendTyping().queue();

		String text = message.getContentDisplay();
		Exchange exchange = new Exchange(message.getId(), address.getScope(), DiscordTranscript.speaker(message), text);
		try {
			Reply reply = address.getAgent().getAgent().respond(exchange);
			post(message, reply.getText());
		} catch (ParleyException failure) {
			log.warn("[Assistant] {} could not answer: {}", address.getAgent().getName(), failure.getMessage());
			if (!address.isListening()) send(message, List.of(texts.resolve(MESSAGES.unavailable(), message.getAuthor().getIdLong())));
		}
	}

	private static void post(Message message, String text) {
		String answer = text.strip();
		if (answer.isEmpty() || answer.equals(ParleyMapping.SKIP)) return;

		send(message, parts(answer));
	}

	private static void send(Message message, List<String> parts) {
		message.reply(parts.getFirst()).setAllowedMentions(List.of()).mentionRepliedUser(false).queue();
		parts.subList(1, parts.size()).forEach(part -> message.getChannel().sendMessage(part).setAllowedMentions(List.of()).queue());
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
