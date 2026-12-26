package me.whereareiam.yui.assistant.agent;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.parley.feature.knowledge.KnowledgeSource;
import me.whereareiam.parley.feature.knowledge.sandbox.model.SandboxPart;
import me.whereareiam.parley.feature.knowledge.source.files.FilesSource;
import me.whereareiam.parley.feature.knowledge.source.git.GitSource;
import me.whereareiam.parley.feature.knowledge.source.git.model.GitSettings;
import me.whereareiam.parley.feature.standing.points.model.Band;
import me.whereareiam.parley.feature.standing.points.model.GrudgeSettings;
import me.whereareiam.parley.feature.standing.points.model.PointsSettings;
import me.whereareiam.parley.model.AgentSettings;
import me.whereareiam.parley.model.ParleySettings;
import me.whereareiam.parley.model.judge.JudgeSettings;
import me.whereareiam.parley.model.judge.ListenSettings;
import me.whereareiam.parley.model.provider.ChainModel;
import me.whereareiam.parley.model.provider.ChainSettings;
import me.whereareiam.parley.model.provider.HealthSettings;
import me.whereareiam.parley.model.provider.ModelReference;
import me.whereareiam.parley.model.provider.ProviderSettings;
import me.whereareiam.parley.model.provider.Thinking;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.assistant.agent.knowledge.model.config.KnowledgeEntry;
import me.whereareiam.yui.assistant.agent.knowledge.model.config.SourceEntry;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.agent.model.config.MessageJudgeEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.AlertEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.GrudgeEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.StandingEntry;
import me.whereareiam.yui.assistant.model.config.AssistantSettings;
import me.whereareiam.yui.assistant.model.config.ChainModelEntry;
import me.whereareiam.yui.assistant.model.config.HealthEntry;
import me.whereareiam.yui.assistant.model.config.JudgeEntry;
import me.whereareiam.yui.assistant.model.config.ProviderEntry;
import me.whereareiam.yui.assistant.model.config.ThinkingEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Turns the plugin's files into Parley's settings: the one place where Yui's config meets Parley's models.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ParleyMapping {
	/**
	 * The providers, chains, judges and health of {@code settings.yml}.
	 *
	 * @param settings the file
	 * @return Parley's settings
	 * @throws IllegalArgumentException when a judge names neither or both of a model and a chain
	 */
	public static @NotNull ParleySettings settings(@NotNull AssistantSettings settings) {
		List<ProviderSettings> providers = settings.getProviders().entrySet().stream()
				.map(entry -> provider(entry.getKey(), entry.getValue()))
				.toList();
		List<ChainSettings> chains = settings.getChains().entrySet().stream()
				.map(entry -> new ChainSettings(entry.getKey(), entry.getValue().stream().map(ParleyMapping::model).toList()))
				.toList();

		List<JudgeSettings> judges = settings.getJudges().entrySet().stream()
				.map(entry -> judge(entry.getKey(), entry.getValue()))
				.toList();

		return new ParleySettings(providers, chains, judges, health(settings.getHealth()));
	}

	/**
	 * The judge of an agent's messages that did not trigger it, for one server: its {@code listen-judge} or
	 * {@code request-judge}.
	 *
	 * @param judge its judge
	 * @param entry the agent's entry, whose mode gives the question when the judge names none, and whose topics it asks
	 *              about
	 * @param name  Yui's name in the server, which the question may ask about
	 * @return Parley's listen settings
	 */
	public static @NotNull ListenSettings judge(@NotNull MessageJudgeEntry judge, @NotNull AgentEntry entry, @NotNull String name) {
		String question = judge.question(entry.getMode());

		return ListenSettings.builder()
				.judge(judge.getJudge())
				.question(question.replace("{name}", name).replace("{topics}", String.join(", ", entry.getTopics())))
				.threshold(judge.getThreshold())
				.lines(judge.getLines())
				.build();
	}

	/**
	 * The same judge, asked whether a message that names the agent is said to it.
	 *
	 * @param judge the agent's judge
	 * @param name  Yui's name in the server
	 * @return Parley's listen settings
	 */
	public static @NotNull ListenSettings named(@NotNull MessageJudgeEntry judge, @NotNull String name) {
		return aboutName(judge, MessageJudgeEntry.NAMED_QUESTION.replace("{name}", name));
	}

	/**
	 * The judge of an agent for a message that is only about it: whether one of its commands does what the talk is about.
	 *
	 * @param judge    the judge's entry
	 * @param name     Yui's name in the server
	 * @param commands its commands, one a line
	 * @return Parley's listen settings
	 */
	public static @NotNull ListenSettings commands(@NotNull MessageJudgeEntry judge, @NotNull String name, @NotNull String commands) {
		return aboutName(judge, MessageJudgeEntry.COMMANDS_QUESTION.replace("{name}", name).replace("{commands}", commands));
	}

	/**
	 * One question of an agent's standing about the last message, asked of the standing's judge.
	 *
	 * @param standing the agent's standing
	 * @param question the question
	 * @return the settings
	 */
	public static @NotNull ListenSettings impression(@NotNull StandingEntry standing, @NotNull String question) {
		return ListenSettings.builder().judge(standing.getJudge()).question(question).build();
	}

	private static ListenSettings aboutName(MessageJudgeEntry judge, String question) {
		return ListenSettings.builder()
				.judge(judge.getJudge())
				.question(question)
				.threshold(MessageJudgeEntry.NAMED_THRESHOLD)
				.lines(judge.getLines())
				.build();
	}

	/**
	 * An agent of {@code agents/}.
	 *
	 * @param name         its name
	 * @param entry        its entry
	 * @param instructions its instructions in their layers
	 * @return Parley's settings of it
	 * @throws IllegalArgumentException when it has the judge of the other mode, or its judge asks about topics it has not
	 */
	public static @NotNull AgentSettings agent(@NotNull String name, @NotNull AgentEntry entry, @NotNull String instructions) {
		checkJudge(name, entry);

		return AgentSettings.builder()
				.name(name)
				.chain(entry.getChain())
				.instructions(instructions)
				.historyLimit(entry.getHistory())
				.historyAge(entry.getHistoryAge() == null ? null : Duration.ofSeconds(entry.getHistoryAge().getSeconds()))
				.toolRounds(entry.getToolRounds())
				.maxReply(entry.getMaxReply())
				.build();
	}

	// A help agent's judge is its request-judge and a chat agent's its listen-judge, so the other one would do nothing;
	// a request-judge's question asks about the agent's topics, so it needs some.
	private static void checkJudge(String name, AgentEntry entry) {
		boolean help = entry.getMode() == AgentMode.HELP;
		MessageJudgeEntry other = help ? entry.getListenJudge() : entry.getRequestJudge();
		if (other != null)
			throw new IllegalArgumentException("The agent " + name + " has a " + (help ? "listen-judge" : "request-judge")
					+ ", which only a " + (help ? "chat" : "help") + " agent has");

		MessageJudgeEntry judge = entry.judge();
		if (judge != null && judge.question(entry.getMode()).contains("{topics}") && entry.getTopics().isEmpty())
			throw new IllegalArgumentException("The judge of the agent " + name + " asks about its topics, but it has none");
	}

	/**
	 * An agent's standing.
	 *
	 * @param entry its {@code standing}
	 * @return the points settings
	 * @throws IllegalArgumentException when the bands do not reach {@code highest}, its alert names a band it has not, or an
	 *                                  apology lifts to one it has not or that reaches 0
	 */
	public static @NotNull PointsSettings points(@NotNull StandingEntry entry) {
		AlertEntry alert = entry.getAlert();
		if (alert != null && entry.getBands().stream().noneMatch(band -> band.getName().equals(alert.getBand())))
			throw new IllegalArgumentException("The standing alert names the band " + alert.getBand() + ", which is not among its bands");

		if (entry.getJudge().isBlank())
			throw new IllegalArgumentException("The standing needs a judge of settings.yml, which decides how messages come across");

		List<Band> bands = entry.getBands().stream().map(band -> new Band(band.getName(), band.getUpTo(), band.getInstruction())).toList();

		return new PointsSettings(entry.getLowest(), entry.getHighest(), entry.getMaxDelta(), bands, grudges(entry.getGrudges()));
	}

	private static GrudgeSettings grudges(@Nullable GrudgeEntry entry) {
		if (entry == null) return GrudgeSettings.lasting();

		return new GrudgeSettings(entry.getFade(), entry.getForgiven(), Duration.ofSeconds(entry.getForgiveEvery().getSeconds()));
	}

	/**
	 * The parts of an agent's sandbox.
	 *
	 * @param entry its {@code knowledge}
	 * @param files the plugin's files, which a source's {@code files} is a folder of
	 * @return the parts
	 * @throws IllegalArgumentException when a source names neither or both of a repository and a folder, or a folder outside
	 *                                  the plugin's own
	 */
	public static @NotNull List<SandboxPart> parts(@NotNull KnowledgeEntry entry, @NotNull ConfigPath files) {
		return entry.getSources().stream().map(source -> new SandboxPart(source(source, files), source.getInclude())).toList();
	}

	private static KnowledgeSource source(SourceEntry source, ConfigPath files) {
		if ((source.getGit() == null) == (source.getFiles() == null))
			throw new IllegalArgumentException("The knowledge source " + source.getName() + " needs either git or files, not both or "
					+ "neither");
		if (source.getFiles() != null) return new FilesSource(source.getName(), inside(files, source));

		return new GitSource(GitSettings.builder()
				.name(source.getName())
				.url(source.getGit())
				.ref(source.getRef())
				.token(source.getToken())
				.build());
	}

	// A folder source lies in the plugin's folder, so a mistyped path cannot hand the agent other files of the machine.
	private static Path inside(ConfigPath files, SourceEntry source) {
		for (Path layer : files.getLayers()) {
			Path root = layer.toAbsolutePath().normalize();
			Path folder = root.resolve(source.getFiles()).normalize();
			if (!folder.startsWith(root) || folder.equals(root))
				throw new IllegalArgumentException("The knowledge source " + source.getName() + " names " + source.getFiles()
						+ ", which does not lie inside plugins/assistant/");
		}

		ConfigPath folder = files.resolve(source.getFiles());

		return folder.find().orElse(folder.getLayers().getLast());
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

	private static ChainModel model(ChainModelEntry entry) {
		ThinkingEntry thinking = entry.getThinking();

		return ChainModel.parse(entry.getModel(), Thinking.of(thinking.getEffort(), thinking.getRoom()));
	}

	private static JudgeSettings judge(String name, JudgeEntry entry) {
		String model = entry.getModel();
		if ((model == null) == (entry.getChain() == null))
			throw new IllegalArgumentException("The judge " + name + " needs either a model or a chain, not both or neither");
		if (model != null) return JudgeSettings.model(name, ModelReference.parse(model));

		return JudgeSettings.chain(name, Objects.requireNonNull(entry.getChain()));
	}

	private static HealthSettings health(HealthEntry entry) {
		return new HealthSettings(Duration.ofSeconds(entry.getDown().getSeconds()), Duration.ofSeconds(entry.getRateLimited().getSeconds()),
				Duration.ofSeconds(entry.getOutOfBalance().getSeconds()));
	}
}
