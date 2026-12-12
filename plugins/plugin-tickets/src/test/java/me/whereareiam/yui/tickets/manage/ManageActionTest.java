package me.whereareiam.yui.tickets.manage;

import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.action.ActionPicker;
import me.whereareiam.yui.api.authority.RecordingChannelAccess;
import me.whereareiam.yui.api.conversation.InMemoryConversationService;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.panel.InMemoryPanelService;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.tickets.entity.TicketClosure;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.model.TicketSettings;
import me.whereareiam.yui.tickets.model.Topic;
import me.whereareiam.yui.tickets.model.Topics;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TicketPanel;
import me.whereareiam.yui.tickets.ticket.TicketRights;
import me.whereareiam.yui.tickets.ticket.TicketTopics;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Manage shows each member only what they may do: a helper the actions of an unclaimed ticket, an opener closing, a
 * reader joining, and under a closed ticket Reopen for its opener.
 */
class ManageActionTest {
	private static final long THREAD = 42L;
	private static final long MARA = 1L;
	private static final long INNA = 2L;
	private static final long READER = 3L;
	private static final long STRANGER = 4L;

	private final Tickets repository = new Tickets();
	private final RecordingChannelAccess access = new RecordingChannelAccess();
	private final InMemoryPanelService panels = new InMemoryPanelService();
	private final RecordingReplies replies = new RecordingReplies();
	private final MessageChannel channel = mock(MessageChannel.class);
	private TicketEntity ticket;
	private ManageAction manage;

	@BeforeEach
	void setUp() {
		when(channel.getIdLong()).thenReturn(THREAD);
		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		Topic topic = new Topic(null, null, List.of());
		beans.addBean("topics", new Topics(Map.of("socialismus", topic, "identica", topic)));
		beans.addBean("settings", new TicketSettings());

		InMemoryConversationService conversations = new InMemoryConversationService(channel);
		conversations.open(TicketConversations.PURPOSE, Map.of(MARA, TicketConversations.OPENER), ConversationOptions.none()).join();
		KeyTextService texts = new KeyTextService();
		TicketPanel panel = new TicketPanel(panels, repository, new TicketTopics(texts), texts, new PlainEmbeds(), mock(JDA.class));
		TicketConversations tickets = new TicketConversations(conversations, access, repository, beans.getBeanProvider(Topics.class),
				beans.getBeanProvider(TicketSettings.class), panel, texts, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
		ManagedTicket managed = new ManagedTicket(repository, tickets, new TicketRights(access), replies);
		manage = new ManageAction(managed, panels, beans.getBeanProvider(Topics.class), texts, new PlainEmbeds());

		ticket = repository.save(new TicketEntity(THREAD, "socialismus", "help", Set.of(MARA), Instant.EPOCH));
		tickets.keepAccess(ticket);
		access.grant(THREAD, INNA, AccessLevel.WRITE);
		access.grant(THREAD, READER, AccessLevel.READ);
	}

	@Test
	void aHelper_SeesWhatAnUnclaimedTicketNeeds() {
		assertEquals(List.of("claim", "pause", "close", "add-opener", "add-helper", "remove", "move"), shownTo(INNA));
	}

	@Test
	void anOpener_Closes_AndAReader_Joins() {
		assertEquals(List.of("close"), shownTo(MARA));
		assertEquals(List.of("join"), shownTo(READER));
	}

	@Test
	void aStranger_IsTurnedAway() {
		manage.manage(context(STRANGER));

		assertEquals(List.of(), panels.getReplies());
		assertEquals(List.of("warning tickets.ticket.panel.denied"), replies.recorded());
	}

	@Test
	void underAClosedTicket_ItsOpenerMayReopenIt() {
		ticket.setClosure(new TicketClosure(Instant.EPOCH, "solved"));

		assertEquals(List.of("reopen"), shownTo(MARA));
	}

	private List<String> shownTo(long member) {
		manage.manage(context(member));

		return panels.getReplies().getLast().getControls().stream().map(ManageActionTest::action).toList();
	}

	private ActionContext context(long member) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(member);
		Fluctlight fluctlight = Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build();

		return new ActionContext(fluctlight, mock(IReplyCallback.class), channel, null, null);
	}

	private static String action(ActionControl control) {
		String action = switch (control) {
			case ActionButton button -> button.getAction();
			case ActionMenu menu -> menu.getAction();
			case ActionPicker picker -> picker.getAction();
			default -> throw new IllegalArgumentException(control.toString());
		};

		return action.substring(action.indexOf(':') + 1);
	}

	// The table of tickets, in memory.
	private static final class Tickets extends InMemoryRepository<TicketEntity, Long> implements TicketRepository {
		private Tickets() {
			super(TicketEntity::getChannelId);
		}

		@Override
		public Optional<TicketEntity> findByChannelId(long channelId) {
			return findAll(ticket -> ticket.getChannelId() == channelId).stream().findFirst();
		}
	}
}
