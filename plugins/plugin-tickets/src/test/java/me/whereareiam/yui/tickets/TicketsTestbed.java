package me.whereareiam.yui.tickets;

import lombok.Getter;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.authority.RecordingChannelAccess;
import me.whereareiam.yui.api.conversation.InMemoryConversationService;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.panel.InMemoryPanelService;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.location.ChannelsCondition;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.model.TicketSettings;
import me.whereareiam.yui.tickets.model.Topic;
import me.whereareiam.yui.tickets.model.Topics;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TicketEmbeds;
import me.whereareiam.yui.tickets.ticket.TicketPanel;
import me.whereareiam.yui.tickets.ticket.TicketTopics;
import me.whereareiam.yui.tickets.ticket.TopicSuggestions;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tickets' conversations without Yui and without Discord, for the tests of what opens and manages tickets: the topics
 * {@code socialismus} and {@code identica}, the latter suggested in the channel {@link #IDENTICA_HELP}, the default
 * {@code settings.yml}, and every ticket held in the thread {@link #THREAD}. Texts resolve to their keys.
 */
@Getter
public final class TicketsTestbed {
	/**
	 * The thread every ticket is held in.
	 */
	public static final long THREAD = 42L;

	/**
	 * The channel where {@code identica} is suggested.
	 */
	public static final long IDENTICA_HELP = 7L;

	private final Tickets repository = new Tickets();
	private final RecordingChannelAccess access = new RecordingChannelAccess();
	private final InMemoryPanelService panels = new InMemoryPanelService();
	private final MessageChannel channel = mock(MessageChannel.class);
	private final InMemoryConversationService conversations = new InMemoryConversationService(channel);
	private final KeyTextService texts = new KeyTextService();
	private final TicketTopics names = new TicketTopics(texts);
	private final Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
	private final HomeGuild home = new FixedHomeGuild(mock(Guild.class));
	private final InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
	private final ObjectProvider<Topics> topics;
	private final ObjectProvider<TicketSettings> settings;
	private final TicketPanel panel;
	private final TicketConversations tickets;
	private final TopicSuggestions suggestions;

	public TicketsTestbed() {
		when(channel.getIdLong()).thenReturn(THREAD);
		Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
		Conditions conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(),
				List.of(new ChannelsCondition(MappedAtlas.empty())));
		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		Map<String, Topic> read = new LinkedHashMap<>();
		read.put("socialismus", new Topic(null, null, List.of()));
		read.put("identica", new Topic(suggest(configura, "[ { channels: [\"" + IDENTICA_HELP + "\"] } ]"), null, List.of()));
		beans.addBean("topics", new Topics(read));
		beans.addBean("settings", new TicketSettings());
		topics = beans.getBeanProvider(Topics.class);
		settings = beans.getBeanProvider(TicketSettings.class);

		panel = new TicketPanel(panels, repository, texts, new TicketEmbeds(settings, names, texts, new PlainEmbeds()), home);
		tickets = new TicketConversations(conversations, access, repository, topics, settings, panel, texts, clock);
		suggestions = new TopicSuggestions(conditions, new DefaultRequirementChecks(new FixedHomeGuild(null), fluctlights), topics);
	}

	private static Requirements suggest(Configura configura, String yaml) {
		try {
			return configura.mapper().readValue(yaml, Requirements.class);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/**
	 * The table of tickets, in memory.
	 */
	public static final class Tickets extends InMemoryRepository<TicketEntity, Long> implements TicketRepository {
		private Tickets() {
			super(TicketEntity::getChannelId);
		}

		@Override
		public Optional<TicketEntity> findByChannelId(long channelId) {
			return findAll(ticket -> ticket.getChannelId() == channelId).stream().findFirst();
		}
	}
}
