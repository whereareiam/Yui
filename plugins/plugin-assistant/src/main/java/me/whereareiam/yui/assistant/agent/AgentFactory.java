package me.whereareiam.yui.assistant.agent;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.Parley;
import me.whereareiam.parley.Transcript;
import me.whereareiam.parley.feature.chance.ChanceFeature;
import me.whereareiam.parley.feature.clock.ClockFeature;
import me.whereareiam.parley.feature.knowledge.sandbox.FolderSandbox;
import me.whereareiam.parley.feature.knowledge.sandbox.SandboxFeature;
import me.whereareiam.parley.feature.knowledge.sandbox.model.SandboxSettings;
import me.whereareiam.parley.feature.memory.notes.NotesFeature;
import me.whereareiam.parley.feature.standing.points.PointsStanding;
import me.whereareiam.parley.feature.standing.points.StandingFeature;
import me.whereareiam.parley.feature.trigger.conditia.TriggerParts;
import me.whereareiam.parley.type.ScopeKind;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.assistant.agent.store.Stores;
import me.whereareiam.yui.assistant.behaviour.Instructions;
import me.whereareiam.yui.assistant.behaviour.Piece;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import me.whereareiam.yui.assistant.model.config.agent.knowledge.KnowledgeEntry;
import me.whereareiam.yui.assistant.tool.ToolSubset;
import me.whereareiam.yui.assistant.type.AgentMode;
import me.whereareiam.yui.assistant.type.OwnTool;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Builds one agent of {@code agents/}: its layered instructions, its standing and notes kept in the database, its
 * sandbox in {@code sandbox/<agent>/}, the general tools it may call, its triggers and its situational pieces.
 */
@Component
@RequiredArgsConstructor
public class AgentFactory {
	/**
	 * What addresses a chat agent whose entry names no triggers.
	 */
	static final String DEFAULT_TRIGGERS = "- any: [assistant:mention:, assistant:reply:]";

	private final @NotNull Stores stores;
	private final @NotNull Clock clock;
	private final @NotNull Conditions conditions;
	private final @NotNull ConfigReader reader;

	/**
	 * Builds an agent.
	 *
	 * @param parley the chains it asks
	 * @param name   its name
	 * @param entry  its entry
	 * @param place  where it lives: the plugin's folder and the server's time zone
	 * @return the running agent
	 * @throws UncheckedIOException     when a file of it cannot be read or its sandbox opened
	 * @throws IllegalArgumentException when its chain, persona, standing, knowledge, triggers or pieces are not valid
	 */
	public @NotNull RunningAgent build(@NotNull Parley parley, @NotNull String name, @NotNull AgentEntry entry, @NotNull Home place) {
		List<AgentFeature> features = new ArrayList<>();
		if (entry.getStanding() != null) {
			PointsStanding standing = new PointsStanding(ParleyMapping.points(entry.getStanding()), stores.standing(name));
			features.add(new StandingFeature(standing));
		}
		if (entry.getMemory() != null) features.add(new NotesFeature(stores.notes(name), clock, entry.getMemory().getNotes(), 200));

		KnowledgeEntry knowledge = entry.getKnowledge();
		FolderSandbox sandbox = knowledge == null ? null : sandbox(name, knowledge, place.getFolder());
		if (knowledge != null) {
			SandboxSettings settings = SandboxSettings.builder().promptFiles(knowledge.getPromptFiles()).build();
			features.add(new SandboxFeature(sandbox, settings));
		}
		features.addAll(general(entry, place.getZone()));

		Transcript transcript = stores.transcript(name, entry.getScope() == ScopeKind.MEMBER);
		String instructions = Instructions.compose(place.getFolder(), name, entry);

		AgentParts parts = new AgentParts(parley, ParleyMapping.agent(name, entry, instructions), transcript, List.copyOf(features));

		return new RunningAgent(name, entry, parts, sandbox, triggers(name, entry), pieces(name, entry));
	}

	// The general tools of Parley the entry names: the clock, and the dice and choice of chance.
	private List<AgentFeature> general(AgentEntry entry, ZoneId zone) {
		List<AgentFeature> features = new ArrayList<>();
		Set<OwnTool> own = entry.getTools().stream().map(OwnTool::of).flatMap(Optional::stream).collect(Collectors.toSet());
		if (own.contains(OwnTool.NOW)) features.add(new ClockFeature(clock, zone));

		Set<String> chance = own.stream()
				.filter(tool -> tool == OwnTool.ROLL || tool == OwnTool.PICK)
				.map(OwnTool::getTool)
				.collect(Collectors.toSet());
		if (!chance.isEmpty()) features.add(new ToolSubset(new ChanceFeature(new Random()), chance));

		return features;
	}

	private DeferredPlace triggers(String name, AgentEntry entry) {
		if (entry.getMode() != AgentMode.CHAT) return null;

		Requirements requires = entry.getTriggers() == null ? reader.parse(DEFAULT_TRIGGERS, Requirements.class) : entry.getTriggers();

		return conditions.deferredPlace("agents." + name + ".triggers", requires, PermissionParts.ACTOR, TriggerParts.HEARD);
	}

	private List<Piece> pieces(String name, AgentEntry entry) {
		List<Piece> pieces = new ArrayList<>();
		for (int index = 0; index < entry.getBehaviour().size(); index++) {
			String path = "agents." + name + ".behaviour[" + index + "].when";
			Requirements requires = entry.getBehaviour().get(index).getWhen();
			DeferredPlace when = conditions.deferredPlace(path, requires, PermissionParts.ACTOR, TriggerParts.HEARD);
			pieces.add(new Piece(when, entry.getBehaviour().get(index).getSay()));
		}

		return pieces;
	}

	private FolderSandbox sandbox(String name, KnowledgeEntry knowledge, Path folder) {
		try {
			return new FolderSandbox(folder.resolve("sandbox").resolve(name), ParleyMapping.parts(knowledge, folder), clock);
		} catch (IOException exception) {
			throw new UncheckedIOException("The sandbox of the agent " + name + " cannot be opened", exception);
		}
	}
}
