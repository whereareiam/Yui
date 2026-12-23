package me.whereareiam.yui.assistant.chat.answer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.exception.ParleyException;
import me.whereareiam.parley.judge.ListenJudge;
import me.whereareiam.parley.model.answer.Finish;
import me.whereareiam.parley.model.answer.Reply;
import me.whereareiam.parley.model.chat.Attachment;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.judge.Judgement;
import me.whereareiam.parley.type.Ending;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.agent.model.config.StaffEntry;
import me.whereareiam.yui.assistant.behaviour.Instructions;
import me.whereareiam.yui.assistant.chat.Addressing;
import me.whereareiam.yui.assistant.chat.AgentLimits;
import me.whereareiam.yui.assistant.chat.StaffButtons;
import me.whereareiam.yui.assistant.message.AssistantMessages;
import me.whereareiam.yui.assistant.message.GeneratedAssistantMessages;
import me.whereareiam.yui.assistant.transcript.DiscordTranscript;
import me.whereareiam.yui.assistant.transcript.MessageText;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.sticker.GuildSticker;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Answers a message as the agent that it addresses, posting the answer as a reply. The limits come first; then, for a
 * message the agent only overheard, its judge, when it has one, decides whether a chat agent's message is meant for it,
 * or whether a help agent's asks for help with its topics; text files attached are read; Yui shows that she is typing
 * until the answer is posted, however long the model takes; an answer longer than a message is posted in several, and
 * nobody is pinged by it. When no model could answer, an addressed agent says so in the member's language, and one that
 * only overheard the message stays silent, as it does when its judge could not judge.
 * An agent that reacted and answered with only {@link Instructions#SKIP} posts nothing; the reaction counts as its
 * answer.
 * When the answer lets the member's standing fall into the agent's alert band, the agent calls for help.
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
	static final Duration TYPING = Duration.ofSeconds(8);

	private final @NotNull Scheduler scheduler;
	private final @NotNull TextService texts;
	private final @NotNull AgentLimits limits;
	private final @NotNull MessageFeatures features;
	private final @NotNull StaffButtons staff;
	// A member's latest message to an agent within their cooldown, answered when it ends, by agent and member.
	private final Map<String, ScheduledJob> held = new ConcurrentHashMap<>();

	/**
	 * Answers a message as the agent it addresses. It runs on the scheduler's thread, never Discord's, since it waits
	 * for the judge, the pieces' conditions and the model.
	 *
	 * @param message the message
	 * @param address the agent that answers it, its scope and whether it only overheard it
	 * @param quiet   how quiet its channel was before it, or {@code null} when not known
	 */
	public void answer(@NotNull Message message, @NotNull Addressing.Address address, @Nullable Duration quiet) {
		RunningAgent agent = address.getAgent();
		long member = message.getAuthor().getIdLong();
		if (!allowed(message, address, quiet)) return;
		if (address.isOverheard() && !judged(message, address)) return;

		ScheduledJob typed = address.isOverheard()
				? null
				: scheduler.every("keep typing", Duration.ZERO, TYPING, () -> message.getChannel().sendTyping().queue());
		try {
			// This runs on the scheduler's thread, never Discord's, so it may wait for the pieces' conditions.
			BoundFeatures bound = features.of(address, message, Addressing.heard(message, quiet)).join();
			List<Attachment> files = agent.getEntry().isReadFiles() ? AttachedFiles.read(message) : List.of();
			Reply reply = agent.agent(bound.getFeatures()).respond(exchange(message, address, files));

			if (bound.getStanding() != null) bound.getStanding().answered();
			boolean shown = bound.reacted() || bound.sticker().isPresent();
			List<String> parts = posted(message, address, reply, bound, shown);
			limits.spend(agent, member, reply.getUsage().total(), !parts.isEmpty() || shown);
			post(message, parts, buttons(agent, message, bound), bound.sticker().orElse(null));
		} catch (ParleyException failure) {
			log.warn("[Assistant] {} could not answer: {}", agent.getName(), failure.getMessage());
			String unavailable = texts.resolve(MESSAGES.unavailable(), message.getAuthor().getIdLong());
			if (!address.isOverheard()) send(message, List.of(unavailable), null, null);
		} finally {
			if (typed != null) typed.cancel();
		}
	}

	// What is posted of the model's reply: its answer, or for a message that addressed the agent and that the model
	// refused, a kind word in the member's language; nothing for a silent answer.
	private List<String> posted(Message message, Addressing.Address address, Reply reply, BoundFeatures bound, boolean shown) {
		String answer = reply.getText().strip();
		if (answer.isEmpty() && reply.getFinish().getEnding() == Ending.REFUSED && !address.isOverheard() && !shown) {
			log.info("[Assistant] {} was refused an answer by its model; the member is told kindly", address.getAgent().getName());
			return List.of(texts.resolve(MESSAGES.refused(), message.getAuthor().getIdLong()));
		}
		if (silent(answer, address, shown, reply.getFinish())) return List.of();

		return parts(bound.written(answer));
	}

	// Whether an answer stays unposted, being empty or only SKIP. A message that addressed the agent should have been
	// answered, so leaving it unanswered, without even a reaction or a sticker, is logged with how the model's answer
	// ended, without the message.
	private static boolean silent(String answer, Addressing.Address address, boolean shown, Finish finish) {
		boolean silent = answer.isEmpty() || answer.equals(Instructions.SKIP);
		if (silent && !shown && !address.isOverheard())
			log.info("[Assistant] {} left a message addressed to it unanswered: {} (it ended {}, with {})", address.getAgent().getName(),
					answer.isEmpty() ? "its answer was empty" : "it answered " + Instructions.SKIP, finish.getEnding(),
					finish.getContent().isEmpty() ? "nothing" : finish.getContent());

		return silent;
	}

	// Whether the agent answers now, by its limits: within the cooldown the message is held, past a day's limit the
	// member is told once (unless the agent only overheard the message).
	private boolean allowed(Message message, Addressing.Address address, @Nullable Duration quiet) {
		switch (limits.check(address.getAgent(), message.getAuthor().getIdLong())) {
			case HOLD -> hold(message, address, quiet);
			case TELL -> {
				String spent = texts.resolve(MESSAGES.spent(), message.getAuthor().getIdLong());
				if (!address.isOverheard()) send(message, List.of(spent), null, null);
			}
			case WAIT -> {
				if (!address.isOverheard())
					log.info("[Assistant] {} leaves a message of {} unanswered: the day's limit is reached and they were told",
							address.getAgent().getName(), message.getAuthor().getIdLong());
			}
			case ANSWER -> {
				return true;
			}
		}

		return false;
	}

	// Within a member's cooldown their latest message waits for it to end and is answered then; an earlier one waiting
	// gives way to it, so a burst gets one answer and nobody is ignored.
	private void hold(Message message, Addressing.Address address, @Nullable Duration quiet) {
		RunningAgent agent = address.getAgent();
		long member = message.getAuthor().getIdLong();
		Optional<Instant> until = limits.cooldownUntil(agent, member);
		if (until.isEmpty()) {
			answer(message, address, quiet);
			return;
		}

		String key = agent.getName() + ":" + member;
		ScheduledJob[] job = new ScheduledJob[1];
		job[0] = scheduler.at("answer a held message", until.get(), () -> {
			if (held.remove(key, job[0])) answer(message, address, quiet);
		});
		ScheduledJob before = held.put(key, job[0]);
		if (before != null) before.cancel();
		log.info("[Assistant] {} holds a message of {} until its cooldown ends at {}", agent.getName(), member, until.get());
	}

	// With a judge, an agent answers a message it overheard only when the judge says yes. The judge's tokens count, not
	// as an answer; when it cannot judge, the agent stays silent, as it does when its models cannot answer.
	private boolean judged(Message message, Addressing.Address address) {
		RunningAgent agent = address.getAgent();
		Optional<ListenJudge> judge = agent.judge(message.getGuild().getSelfMember().getEffectiveName());
		if (judge.isEmpty()) return true;

		String asked = switch (agent.getEntry().getMode()) {
			case HELP -> "a request for help";
			case CHAT -> "meant for it";
		};
		try {
			Judgement judgement = judge.get().judge(exchange(message, address, List.of()));
			limits.spend(agent, message.getAuthor().getIdLong(), judgement.getUsage().total(), false);
			log.info("[Assistant] {} judged a message {} with {}: {}", agent.getName(), asked, judgement.getProbability(),
					judgement.isMeant() ? "answers" : "stays silent");

			return judgement.isMeant();
		} catch (ParleyException failure) {
			log.warn("[Assistant] {} could not judge whether a message is {}: {}", agent.getName(), asked, failure.getMessage());
			return false;
		}
	}

	private static Exchange exchange(Message message, Addressing.Address address, List<Attachment> files) {
		String text = MessageText.of(message, message.getJDA().getSelfUser().getIdLong());

		return new Exchange(message.getId(), address.getScope(), DiscordTranscript.speaker(message), text, files);
	}

	// The staff buttons, when the agent offered staff help in this answer.
	private ActionRow buttons(RunningAgent agent, Message message, BoundFeatures bound) {
		StaffEntry entry = agent.getEntry().getStaff();
		Optional<String> offered = bound.getStaff() == null ? Optional.empty() : bound.getStaff().offered();
		if (entry == null || offered.isEmpty()) return null;

		return staff.row(message, entry.getRole(), offered.get());
	}

	// The answer's messages, with the sticker the agent chose on the first, or the sticker alone when it wrote nothing.
	private static void post(Message message, List<String> parts, @Nullable ActionRow buttons, @Nullable GuildSticker sticker) {
		if (!parts.isEmpty()) {
			send(message, parts, buttons, sticker);
			return;
		}

		if (sticker != null) message.replyStickers(sticker).mentionRepliedUser(false).setAllowedMentions(List.of()).queue();
	}

	private static void send(Message message, List<String> parts, @Nullable ActionRow buttons, @Nullable GuildSticker sticker) {
		for (int index = 0; index < parts.size(); index++) {
			boolean last = index == parts.size() - 1;
			String part = MessageText.harmless(parts.get(index));
			MessageCreateAction request = index == 0
					? message.reply(part).mentionRepliedUser(false)
					: message.getChannel().sendMessage(part);

			request.setAllowedMentions(List.of());
			if (index == 0 && sticker != null) request.setStickers(sticker);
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
