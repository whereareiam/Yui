package me.whereareiam.yui.assistant.conversation.stage;

import me.whereareiam.conditia.ConditionScope;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.configura.Configura;
import me.whereareiam.parley.Parley;
import me.whereareiam.parley.ProviderProtocol;
import me.whereareiam.parley.feature.trigger.conditia.type.MentionCondition;
import me.whereareiam.parley.feature.trigger.conditia.type.PatternCondition;
import me.whereareiam.parley.feature.trigger.conditia.type.QuietCondition;
import me.whereareiam.parley.feature.trigger.conditia.type.ReplyCondition;
import me.whereareiam.parley.feature.trigger.conditia.type.WordsCondition;
import me.whereareiam.parley.model.ParleySettings;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.assistant.Assistant;
import me.whereareiam.yui.assistant.agent.AgentFactory;
import me.whereareiam.yui.assistant.agent.ParleyMapping;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.behaviour.AgentConditions;
import me.whereareiam.yui.assistant.conversation.model.config.Conversation;
import me.whereareiam.yui.assistant.conversation.model.config.Rules;
import me.whereareiam.yui.assistant.conversation.stage.standin.AnyAtlas;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.location.ChannelsCondition;
import me.whereareiam.yui.common.permission.member.JoinedCondition;
import org.jetbrains.annotations.NotNull;
import org.threeten.extra.MutableClock;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * A server's own agents, built from its configuration files as Yui builds them, for playing conversations with.
 */
public final class Stage {
	private final AnyAtlas atlas = new AnyAtlas();
	private final Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, () -> atlas);
	private final ConfigReader reader = new ConfiguraReader(configura);
	private final ConfigPath files;
	private final Path data;
	private final Map<String, AgentEntry> agents = new LinkedHashMap<>();
	private final ParleySettings settings;
	private final List<ProviderProtocol> protocols;

	/**
	 * Reads the agents and their providers.
	 *
	 * @param files     the folder {@code plugins/assistant} of the server's configuration, in its layers
	 * @param data      where the agents' knowledge is kept between runs
	 * @param keys      the values of the providers' keys that the files name as {@code ${NAME}}, by name
	 * @param protocols the protocols the providers speak
	 */
	public Stage(@NotNull ConfigPath files, @NotNull Path data, @NotNull Map<String, String> keys,
				 @NotNull List<ProviderProtocol> protocols) {
		this.files = files;
		this.data = data;
		this.settings = ParleyMapping.settings(new ProviderKeys(keys).settings(configura, files));
		this.protocols = protocols;
		reader.readFolder(files.resolve("agents"), AgentEntry.class, ConfigReader.Uniqueness.ACROSS_FILES).values().forEach(agents::putAll);
	}

	/**
	 * Reads the conversations of a folder, by {@code <file>/<name>}.
	 *
	 * @param folder the folder
	 * @return the conversations, in the files' order
	 */
	public @NotNull Map<String, Conversation> conversations(@NotNull Path folder) {
		Map<String, Conversation> found = new LinkedHashMap<>();
		reader.readFolder(ConfigPath.of(folder), Conversation.class, ConfigReader.Uniqueness.PER_FILE).forEach((file, entries) ->
				entries.forEach((name, conversation) -> found.put(file + "/" + name, conversation)));

		return found;
	}

	/**
	 * Reads what counts for every conversation.
	 *
	 * @param file the file, without its extension
	 * @return the rules
	 */
	public @NotNull Rules rules(@NotNull Path file) {
		return reader.read(ConfigPath.of(file), new Rules());
	}

	/**
	 * Sets a conversation up: a channel of its own with the agents that hear it.
	 *
	 * @param conversation the conversation
	 * @param rules        what counts for every conversation
	 * @return the scene, ready to be played
	 * @throws IllegalArgumentException when no agent hears the conversation's channel
	 */
	public @NotNull Scene scene(@NotNull Conversation conversation, @NotNull Rules rules) {
		MutableClock clock = MutableClock.of(rules.getAt() == null ? Instant.now() : Instant.parse(rules.getAt()), ZoneOffset.UTC);
		long channel = atlas.id(ChannelRef.of(conversation.getChannel()));
		Room room = new Room(channel, clock);
		Memory.Regards regards = new Memory.Regards();
		// Parley goes by the conversation's clock too: by another it would leave out what was said before as too old.
		Parley parley = Parley.of(settings, protocols, clock);
		AgentConditions bound = new AgentConditions(conditions(clock), reader);

		AgentFactory factory = new AgentFactory(Memory.stores(regards, room.getJda()), clock, bound, files);

		List<RunningAgent> hearing = agents.entrySet().stream()
				.filter(agent -> agent.getValue().getChannels().stream().anyMatch(named -> atlas.ids(named).contains(channel)))
				.map(agent -> filled(() -> factory.build(parley, agent.getKey(), agent.getValue(), data)))
				.toList();
		if (hearing.isEmpty()) throw new IllegalArgumentException("No agent hears the channel " + conversation.getChannel());

		return new Scene(conversation, room, clock, hearing, regards, Backstage.of(atlas, clock, room, rules));
	}

	// Knowledge is fetched once and then kept, so a run asks no repository for what the one before it has. An agent finds what
	// is there as it is built, so two of the same name are built one after the other.
	private synchronized RunningAgent filled(Supplier<RunningAgent> built) {
		RunningAgent agent = built.get();
		if (agent.getSandbox() == null) return agent;

		try {
			agent.getSandbox().fillOnce();
		} catch (IOException exception) {
			throw new UncheckedIOException("The knowledge of " + agent.getName() + " cannot be fetched", exception);
		}

		return agent;
	}

	private Conditions conditions(Clock clock) {
		Conditions conditions = new PermissionConfiguration().conditions(configura, clock,
				List.of(new ChannelsCondition(atlas), new JoinedCondition()));
		ConditionScope assistant = conditions.scope(Assistant.ID);
		List.of(new WordsCondition(), new PatternCondition(), new MentionCondition(), new ReplyCondition(), new QuietCondition())
				.forEach(assistant::register);

		return conditions;
	}
}
