package me.whereareiam.yui.assistant.agent;

import lombok.RequiredArgsConstructor;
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
import me.whereareiam.parley.type.ScopeKind;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.assistant.agent.knowledge.model.config.KnowledgeEntry;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.agent.store.Stores;
import me.whereareiam.yui.assistant.behaviour.AgentConditions;
import me.whereareiam.yui.assistant.behaviour.Instructions;
import me.whereareiam.yui.assistant.tool.ToolSubset;
import me.whereareiam.yui.assistant.tool.VersionFeature;
import me.whereareiam.yui.assistant.type.OwnTool;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;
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
	private final @NotNull Stores stores;
	private final @NotNull Clock clock;
	private final @NotNull AgentConditions conditions;
	private final @NotNull ConfigPath files;

	/**
	 * Builds an agent.
	 *
	 * @param parley the chains it asks
	 * @param name   its name
	 * @param entry  its entry
	 * @param folder the folder the plugin keeps its own data in, {@code sandbox/} among it
	 * @return the running agent
	 * @throws UncheckedIOException     when a file of it cannot be read or its sandbox opened
	 * @throws IllegalArgumentException when its chain, persona, standing, knowledge, judge, triggers or pieces are not valid
	 */
	public @NotNull RunningAgent build(@NotNull Parley parley, @NotNull String name, @NotNull AgentEntry entry, @NotNull Path folder) {
		List<AgentFeature> features = new ArrayList<>();
		PointsStanding standing = entry.getStanding() == null
				? null
				: new PointsStanding(ParleyMapping.points(entry.getStanding()), stores.standing(name), clock);
		if (standing != null) features.add(new StandingFeature(standing));
		if (entry.getMemory() != null) features.add(new NotesFeature(stores.notes(name), clock, entry.getMemory().getNotes(), 200));

		KnowledgeEntry knowledge = entry.getKnowledge();
		FolderSandbox sandbox = knowledge == null ? null : sandbox(name, knowledge, folder);
		if (knowledge != null) {
			SandboxSettings settings = SandboxSettings.builder().promptFiles(knowledge.getPromptFiles()).build();
			features.add(new SandboxFeature(sandbox, settings));
		}
		features.addAll(general(entry));

		Transcript transcript = stores.transcript(name, entry.getScope() == ScopeKind.MEMBER);
		String instructions = Instructions.compose(files, name, entry);

		AgentParts parts = new AgentParts(parley, ParleyMapping.agent(name, entry, instructions), transcript, List.copyOf(features));

		return new RunningAgent(name, entry, parts, sandbox, standing, conditions.triggers(name, entry), conditions.considers(name, entry),
				conditions.pieces(name, entry));
	}

	// The general tools the entry names: Parley's clock, and the dice and choice of chance, and Yui's version.
	private List<AgentFeature> general(AgentEntry entry) {
		List<AgentFeature> features = new ArrayList<>();
		Set<OwnTool> own = entry.getTools().stream().map(OwnTool::of).flatMap(Optional::stream).collect(Collectors.toSet());
		if (own.contains(OwnTool.NOW)) features.add(new ClockFeature(clock, clock.getZone()));
		if (own.contains(OwnTool.VERSION)) features.add(new VersionFeature());

		Set<String> chance = own.stream()
				.filter(tool -> tool == OwnTool.ROLL || tool == OwnTool.PICK)
				.map(OwnTool::getTool)
				.collect(Collectors.toSet());
		if (!chance.isEmpty()) features.add(new ToolSubset(new ChanceFeature(new Random()), chance));

		return features;
	}

	private FolderSandbox sandbox(String name, KnowledgeEntry knowledge, Path folder) {
		try {
			return new FolderSandbox(folder.resolve("sandbox").resolve(name), ParleyMapping.parts(knowledge, files), clock);
		} catch (IOException exception) {
			throw new UncheckedIOException("The sandbox of the agent " + name + " cannot be opened", exception);
		}
	}
}
