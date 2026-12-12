package me.whereareiam.yui.assistant.agent;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.Place;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.parley.Agent;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.Transcript;
import me.whereareiam.parley.common.Parley;
import me.whereareiam.parley.feature.knowledge.sandbox.FolderSandbox;
import me.whereareiam.parley.feature.knowledge.sandbox.SandboxFeature;
import me.whereareiam.parley.feature.knowledge.sandbox.model.SandboxSettings;
import me.whereareiam.parley.feature.standing.points.PointsStanding;
import me.whereareiam.parley.feature.standing.points.StandingFeature;
import me.whereareiam.parley.feature.trigger.conditia.TriggerParts;
import me.whereareiam.parley.type.ScopeKind;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import me.whereareiam.yui.assistant.model.config.agent.KnowledgeEntry;
import me.whereareiam.yui.assistant.repository.StandingRepository;
import me.whereareiam.yui.assistant.repository.TurnRepository;
import me.whereareiam.yui.assistant.transcript.DiscordTranscript;
import me.whereareiam.yui.assistant.transcript.MemberTranscript;
import me.whereareiam.yui.assistant.type.AgentMode;
import net.dv8tion.jda.api.JDA;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds one agent of {@code agents.yml}: its history from Discord or, for scope {@code member}, from the database,
 * its standing kept in the database, and its sandbox in {@code sandbox/<agent>/}.
 */
@Component
@RequiredArgsConstructor
public class AgentFactory {
	/**
	 * What addresses a chat agent whose entry names no triggers.
	 */
	static final String DEFAULT_TRIGGERS = "- any: [assistant:mention:, assistant:reply:]";

	private final @NotNull StandingRepository standing;
	private final @NotNull TurnRepository turns;
	private final @NotNull JDA jda;
	private final @NotNull Clock clock;
	private final @NotNull Conditions conditions;
	private final @NotNull ConfigReader reader;

	/**
	 * Builds an agent.
	 *
	 * @param parley the chains it asks
	 * @param name   its name
	 * @param entry  its entry
	 * @param folder the plugin's folder
	 * @return the running agent
	 * @throws UncheckedIOException     when its sandbox's folder cannot be opened
	 * @throws IllegalArgumentException when its chain, standing or knowledge is not valid
	 */
	public @NotNull RunningAgent build(@NotNull Parley parley, @NotNull String name, @NotNull AgentEntry entry, @NotNull Path folder) {
		List<AgentFeature> features = new ArrayList<>();
		if (entry.getStanding() != null) {
			PointsStanding points = new PointsStanding(ParleyMapping.points(entry.getStanding()), new DatabaseStanding(standing, name));
			features.add(new StandingFeature(points));
		}

		KnowledgeEntry knowledge = entry.getKnowledge();
		FolderSandbox sandbox = knowledge == null ? null : sandbox(name, knowledge, folder);
		if (knowledge != null) {
			SandboxSettings settings = SandboxSettings.builder().promptFiles(knowledge.getPromptFiles()).build();
			features.add(new SandboxFeature(sandbox, settings));
		}

		Transcript transcript = entry.getScope() == ScopeKind.MEMBER
				? new MemberTranscript(turns, name, clock)
				: new DiscordTranscript(jda);

		Agent agent = parley.agent(ParleyMapping.agent(name, entry), transcript, features);

		return new RunningAgent(name, entry, agent, sandbox, triggers(name, entry));
	}

	// A chat agent's triggers, about the message heard and the member who wrote it.
	private Place triggers(String name, AgentEntry entry) {
		if (entry.getMode() != AgentMode.CHAT) return null;

		Requirements requires = entry.getTriggers() == null ? reader.parse(DEFAULT_TRIGGERS, Requirements.class) : entry.getTriggers();

		return conditions.place("agents." + name + ".triggers", requires, PermissionParts.ACTOR, TriggerParts.HEARD);
	}

	private FolderSandbox sandbox(String name, KnowledgeEntry knowledge, Path folder) {
		try {
			return new FolderSandbox(folder.resolve("sandbox").resolve(name), ParleyMapping.parts(knowledge, folder), clock);
		} catch (IOException exception) {
			throw new UncheckedIOException("The sandbox of the agent " + name + " cannot be opened", exception);
		}
	}
}
