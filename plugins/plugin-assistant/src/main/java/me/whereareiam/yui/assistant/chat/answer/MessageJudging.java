package me.whereareiam.yui.assistant.chat.answer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.exception.ParleyException;
import me.whereareiam.parley.judge.ListenJudge;
import me.whereareiam.parley.model.judge.Judgement;
import me.whereareiam.yui.api.command.CommandService;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.behaviour.CommandsFeature;
import me.whereareiam.yui.assistant.chat.Addressing;
import me.whereareiam.yui.assistant.chat.AgentLimits;
import me.whereareiam.yui.assistant.transcript.DiscordTranscript;
import me.whereareiam.yui.assistant.type.AgentMode;
import me.whereareiam.yui.assistant.type.Attention;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Asks an agent's judge, when it has one, about a message that did not trigger the agent. A message the agent only
 * overheard is answered when a chat agent's is meant for it, or a help agent's asks for help with its topics. One that
 * names the agent is answered when it is said to the agent, or asks a help agent for help; otherwise it is about the agent,
 * which joins in when the judge finds that the talk is about what one of its commands does, and else stays silent. The
 * judge's tokens count towards the limits, not as an answer.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageJudging {
	private final @NotNull AgentLimits limits;
	private final @NotNull CommandService commands;
	private final @NotNull TextService texts;

	/**
	 * Judges a message; it waits for the judge.
	 *
	 * @param message the message
	 * @param address the agent that hears it, and how the message concerns it
	 * @return how the message reaches the agent once judged, or empty when the agent stays silent
	 */
	public @NotNull Optional<Addressing.Address> judged(@NotNull Message message, @NotNull Addressing.Address address) {
		if (address.getAgent().getEntry().judge() == null) return Optional.of(address);

		return switch (address.getAttention()) {
			case ADDRESSED, DISCUSSED -> Optional.of(address);
			case NAMED -> named(message, address);
			case OVERHEARD -> meant(message, address).filter(meant -> meant).map(meant -> address);
		};
	}

	// A name that could not be judged goes to the agent, which tells itself. In a help channel a message that speaks about
	// Yui may still ask for help with her, so there the agent's own question is asked as well.
	private Optional<Addressing.Address> named(Message message, Addressing.Address address) {
		RunningAgent agent = address.getAgent();
		Optional<Boolean> said = ask(message, address, agent.namedJudge(yui(message)), "said to it");
		if (said.isEmpty()) return Optional.of(address);
		if (said.get()) return Optional.of(address.withAttention(Attention.ADDRESSED));

		if (agent.getEntry().getMode() == AgentMode.HELP) {
			Optional<Boolean> request = meant(message, address);
			if (request.isEmpty()) return Optional.of(address);
			if (request.get()) return Optional.of(address.withAttention(Attention.ADDRESSED));
		}

		return command(message, address).map(address::about);
	}

	// The command the talk is about, which it joins in with. The judge picks it, since a small model told to do that itself
	// stays silent or names another; it is asked about each command only once the talk is about one at all. Nobody asked the
	// agent, so without the judge's answer it stays silent.
	private Optional<String> command(Message message, Addressing.Address address) {
		RunningAgent agent = address.getAgent();
		if (!agent.getEntry().isCommands()) return Optional.empty();

		List<String> usable = CommandsFeature.of(commands, texts, message).join().usable();
		if (usable.isEmpty() || !aboutCommands(message, address, usable).map(Judgement::isMeant).orElse(false)) return Optional.empty();
		if (usable.size() == 1) return Optional.of(usable.getFirst());

		Map<String, Double> likely = new LinkedHashMap<>();
		for (String command : usable)
			aboutCommands(message, address, List.of(command)).filter(Judgement::isMeant)
					.ifPresent(judgement -> likely.put(command, judgement.getProbability()));

		return likely.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey);
	}

	private Optional<Judgement> aboutCommands(Message message, Addressing.Address address, List<String> asked) {
		return judgement(message, address, address.getAgent().commandsJudge(yui(message), String.join("\n", asked)), "about its commands");
	}

	private Optional<Boolean> meant(Message message, Addressing.Address address) {
		String asked = switch (address.getAgent().getEntry().getMode()) {
			case HELP -> "a request for help";
			case CHAT -> "meant for it";
		};

		return ask(message, address, address.getAgent().judge(yui(message)), asked);
	}

	// The judge's answer, or empty when it could not judge.
	private Optional<Boolean> ask(Message message, Addressing.Address address, Optional<ListenJudge> judge, String asked) {
		return judgement(message, address, judge, asked).map(Judgement::isMeant);
	}

	private Optional<Judgement> judgement(Message message, Addressing.Address address, Optional<ListenJudge> judge, String asked) {
		RunningAgent agent = address.getAgent();
		try {
			Judgement judgement = judge.orElseThrow().judge(DiscordTranscript.exchange(message, address.getScope(), List.of()));
			limits.spend(agent, message.getAuthor().getIdLong(), judgement.getUsage(), false);
			log.info("[Assistant] {} judged a message {} with {}: {}", agent.getName(), asked, judgement.getProbability(),
					outcome(address, judgement.isMeant()));

			return Optional.of(judgement);
		} catch (ParleyException failure) {
			log.warn("[Assistant] {} could not judge whether a message is {}: {}", agent.getName(), asked, failure.getMessage());
			return Optional.empty();
		}
	}

	private static String outcome(Addressing.Address address, boolean meant) {
		if (meant) return "answers";

		return address.getAttention() == Attention.NAMED ? "need not answer" : "stays silent";
	}

	private static String yui(Message message) {
		return message.getGuild().getSelfMember().getEffectiveName();
	}
}
