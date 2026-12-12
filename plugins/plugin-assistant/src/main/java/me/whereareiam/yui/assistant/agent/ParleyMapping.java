package me.whereareiam.yui.assistant.agent;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.parley.feature.knowledge.KnowledgeSource;
import me.whereareiam.parley.feature.knowledge.sandbox.model.SandboxPart;
import me.whereareiam.parley.feature.knowledge.source.files.FilesSource;
import me.whereareiam.parley.feature.knowledge.source.git.GitSource;
import me.whereareiam.parley.feature.knowledge.source.git.model.GitSettings;
import me.whereareiam.parley.feature.standing.points.model.Band;
import me.whereareiam.parley.feature.standing.points.model.PointsSettings;
import me.whereareiam.parley.model.AgentSettings;
import me.whereareiam.parley.model.ParleySettings;
import me.whereareiam.parley.model.provider.ChainSettings;
import me.whereareiam.parley.model.provider.HealthSettings;
import me.whereareiam.parley.model.provider.ModelReference;
import me.whereareiam.parley.model.provider.ProviderSettings;
import me.whereareiam.yui.assistant.model.config.AssistantSettings;
import me.whereareiam.yui.assistant.model.config.HealthEntry;
import me.whereareiam.yui.assistant.model.config.ProviderEntry;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import me.whereareiam.yui.assistant.model.config.agent.KnowledgeEntry;
import me.whereareiam.yui.assistant.model.config.agent.SourceEntry;
import me.whereareiam.yui.assistant.model.config.agent.StandingEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/**
 * Turns the plugin's files into Parley's settings: the one place where Yui's config meets Parley's models.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ParleyMapping {
	/**
	 * What a chat agent answers when a message it listens to is not meant for it; such an answer is not posted.
	 */
	public static final String SKIP = "[skip]";

	/**
	 * Told to chat agents, which also hear messages not meant for them while they listen.
	 */
	static final String LISTENING = "You also read messages in this chat that may not be meant for you. When the last message "
			+ "is not meant for you and needs no answer from you, answer with only " + SKIP + ".";

	/**
	 * The providers, chains and health of {@code settings.yml}.
	 *
	 * @param settings the file
	 * @return Parley's settings
	 */
	public static @NotNull ParleySettings settings(@NotNull AssistantSettings settings) {
		List<ProviderSettings> providers = settings.getProviders().entrySet().stream()
				.map(entry -> provider(entry.getKey(), entry.getValue()))
				.toList();
		List<ChainSettings> chains = settings.getChains().entrySet().stream()
				.map(entry -> new ChainSettings(entry.getKey(), entry.getValue().stream().map(ModelReference::parse).toList()))
				.toList();

		return new ParleySettings(providers, chains, health(settings.getHealth()));
	}

	/**
	 * An agent of {@code agents.yml}.
	 *
	 * @param name  its name
	 * @param entry its entry
	 * @return Parley's settings of it
	 */
	public static @NotNull AgentSettings agent(@NotNull String name, @NotNull AgentEntry entry) {
		String instructions = entry.getMode() == AgentMode.CHAT
				? entry.getInstructions().strip() + "\n\n" + LISTENING
				: entry.getInstructions();

		return AgentSettings.builder()
				.name(name)
				.chain(entry.getChain())
				.instructions(instructions)
				.historyLimit(entry.getHistory())
				.toolRounds(entry.getToolRounds())
				.build();
	}

	/**
	 * An agent's standing.
	 *
	 * @param entry its {@code standing}
	 * @return the points settings
	 */
	public static @NotNull PointsSettings points(@NotNull StandingEntry entry) {
		List<Band> bands = entry.getBands().stream().map(band -> new Band(band.getName(), band.getUpTo(), band.getInstruction())).toList();

		return new PointsSettings(entry.getLowest(), entry.getHighest(), entry.getMaxDelta(), bands);
	}

	/**
	 * The parts of an agent's sandbox.
	 *
	 * @param entry  its {@code knowledge}
	 * @param folder the plugin's folder, which a source's {@code files} is relative to
	 * @return the parts
	 * @throws IllegalArgumentException when a source names neither or both of a repository and a folder
	 */
	public static @NotNull List<SandboxPart> parts(@NotNull KnowledgeEntry entry, @NotNull Path folder) {
		return entry.getSources().stream().map(source -> new SandboxPart(source(source, folder), source.getInclude())).toList();
	}

	private static KnowledgeSource source(SourceEntry source, Path folder) {
		if ((source.getGit() == null) == (source.getFiles() == null))
			throw new IllegalArgumentException("The knowledge source " + source.getName() + " needs either git or files, not both or "
					+ "neither");
		if (source.getFiles() != null) return new FilesSource(source.getName(), folder.resolve(source.getFiles()));

		return new GitSource(GitSettings.builder()
				.name(source.getName())
				.url(source.getGit())
				.ref(source.getRef())
				.token(source.getToken())
				.build());
	}

	private static ProviderSettings provider(String name, ProviderEntry entry) {
		return ProviderSettings.builder()
				.name(name)
				.protocol(entry.getProtocol())
				.url(entry.getUrl())
				.key(entry.getKey())
				.timeout(Duration.ofSeconds(entry.getTimeout().getSeconds()))
				.maxTokens(entry.getMaxTokens())
				.balanceMarkers(entry.getBalanceMarkers())
				.build();
	}

	private static HealthSettings health(HealthEntry entry) {
		return new HealthSettings(Duration.ofSeconds(entry.getDown().getSeconds()), Duration.ofSeconds(entry.getRateLimited().getSeconds()),
				Duration.ofSeconds(entry.getOutOfBalance().getSeconds()));
	}
}
