package me.whereareiam.yui.assistant.chat.answer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.exception.ParleyException;
import me.whereareiam.parley.judge.ListenJudge;
import me.whereareiam.parley.model.answer.Reply;
import me.whereareiam.parley.model.chat.Attachment;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.judge.Judgement;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.behaviour.Instructions;
import me.whereareiam.yui.assistant.chat.Addressing;
import me.whereareiam.yui.assistant.chat.AgentLimits;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Answers a message as the agent that it addresses, posting the answer as a reply. The limits come first; then, for an
 * agent that only listens and has a listen judge, the judge decides whether the message is meant for it; text files
 * attached are read; Yui shows that she is typing until the answer is posted, however long the model takes; an answer
 * longer than a message is posted in several, and nobody is pinged by it. When no model could answer, an addressed
 * agent says so in the member's language, and a listening one stays silent, as it does when its judge could not judge.
 * An agent that reacted and answered with only {@link Instructions#SKIP} posts nothing; the reaction counts as its
 * answer.
 * When the answer lets the member's standing fall into the agent's alert band, the agent calls for help.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class Replier {
	private static final Pattern MENTION = Pattern.compile("@(?:everyone|here)\\b|<(?:@[!&]?|#)\\d+>");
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
	 * @param address the agent that answers it, its scope and whether it only listens
	 * @param quiet   how quiet its channel was before it, or {@code null} when not known
	 */
	public void answer(@NotNull Message message, @NotNull Addressing.Address address, @Nullable Duration quiet) {
		RunningAgent agent = address.getAgent();
		long member = message.getAuthor().getIdLong();
		if (!allowed(message, address, quiet)) return;
		if (address.isListening() && !meant(message, address)) return;

		ScheduledJob typed = address.isListening()
				? null
				: scheduler.every("keep typing", Duration.ZERO, TYPING, () -> message.getChannel().sendTyping().queue());
		try {
			// This runs on the scheduler's thread, never Discord's, so it may wait for the pieces' conditions.
			BoundFeatures bound = features.of(address, message, Addressing.heard(message, quiet)).join();
			List<Attachment> files = agent.getEntry().isReadFiles() ? AttachedFiles.read(message) : List.of();
			Reply reply = agent.agent(bound.getFeatures()).respond(exchange(message, address, files));

			if (bound.getStanding() != null) bound.getStanding().answered();
			String answer = reply.getText().strip();
			boolean silent = silent(answer, address, bound.reacted());
			limits.spend(agent, member, reply.getUsage().total(), !silent || bound.reacted());
			if (silent) return;

			send(message, parts(answer), buttons(agent, message, bound));
		} catch (ParleyException failure) {
			log.warn("[Assistant] {} could not answer: {}", agent.getName(), failure.getMessage());
			String unavailable = texts.resolve(MESSAGES.unavailable(), message.getAuthor().getIdLong());
			if (!address.isListening()) send(message, List.of(unavailable), null);
		} finally {
			if (typed != null) typed.cancel();
		}
	}

	// Whether an answer stays unposted, being empty or only SKIP. A message that addressed the agent should have been
	// answered, so leaving it unanswered, without even a reaction, is logged, without the message.
	private static boolean silent(String answer, Addressing.Address address, boolean reacted) {
		boolean silent = answer.isEmpty() || answer.equals(Instructions.SKIP);
		if (silent && !reacted && !address.isListening())
			log.info("[Assistant] {} left a message addressed to it unanswered: {}", address.getAgent().getName(),
					answer.isEmpty() ? "its answer was empty" : "it answered " + Instructions.SKIP);

		return silent;
	}

	// Whether the agent answers now, by its limits: within the cooldown the message is held, past a day's limit the
	// member is told once (unless the agent only listens).
	private boolean allowed(Message message, Addressing.Address address, @Nullable Duration quiet) {
		switch (limits.check(address.getAgent(), message.getAuthor().getIdLong())) {
			case HOLD -> hold(message, address, quiet);
			case TELL -> {
				if (!address.isListening()) send(message, List.of(texts.resolve(MESSAGES.spent(), message.getAuthor().getIdLong())), null);
			}
			case WAIT -> {
				if (!address.isListening())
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

	// With a listen judge, a listening agent answers only what the judge holds meant for it. The judge's tokens count, not
	// as an answer; when it cannot judge, the agent stays silent, as it does when its models cannot answer.
	private boolean meant(Message message, Addressing.Address address) {
		RunningAgent agent = address.getAgent();
		Optional<ListenJudge> judge = agent.listenJudge(message.getGuild().getSelfMember().getEffectiveName());
		if (judge.isEmpty()) return true;

		try {
			Judgement judgement = judge.get().judge(exchange(message, address, List.of()));
			limits.spend(agent, message.getAuthor().getIdLong(), judgement.getUsage().total(), false);
			log.info("[Assistant] {} judged a message meant for it with {}: {}", agent.getName(), judgement.getProbability(),
					judgement.isMeant() ? "answers" : "stays silent");

			return judgement.isMeant();
		} catch (ParleyException failure) {
			log.warn("[Assistant] {} could not judge whether a message is meant for it: {}", agent.getName(), failure.getMessage());
			return false;
		}
	}

	private static Exchange exchange(Message message, Addressing.Address address, List<Attachment> files) {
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
			String part = harmless(parts.get(index));
			MessageCreateAction request = index == 0
					? message.reply(part).mentionRepliedUser(false)
					: message.getChannel().sendMessage(part);
			request.setAllowedMentions(List.of());
			if (last && buttons != null) request.setComponents(buttons);
			request.queue();
		}
	}

	/**
	 * An answer as plain text: {@code @everyone}, {@code @here} and the codes of user, role and channel mentions get a
	 * zero-width space after their first sign, so Discord shows them as written instead of as mentions. No answer pings
	 * anyone (its allowed mentions are none), and an agent repeating what it was tricked into writing must not look as
	 * if it did.
	 *
	 * @param text an agent's answer
	 * @return the answer with every mention written out
	 */
	static @NotNull String harmless(@NotNull String text) {
		return MENTION.matcher(text)
				.replaceAll(match -> Matcher.quoteReplacement(match.group().charAt(0) + "\u200B" + match.group().substring(1)));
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
