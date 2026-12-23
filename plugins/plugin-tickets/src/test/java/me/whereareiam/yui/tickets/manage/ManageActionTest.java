package me.whereareiam.yui.tickets.manage;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.action.ActionPicker;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.panel.InMemoryPanelService;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.tickets.TicketsTestbed;
import me.whereareiam.yui.tickets.api.OpenerDetail;
import me.whereareiam.yui.tickets.entity.TicketClosure;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.manage.detail.OpenerDetails;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TicketRights;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Manage shows each member only what they may do: a helper the actions of an unclaimed ticket, an opener closing, a
 * reader joining, and under a closed ticket Reopen for its opener. What other plugins know of the openers is shown to
 * helpers alone.
 */
class ManageActionTest {
	private static final long THREAD = TicketsTestbed.THREAD;
	private static final long MARA = 1L;
	private static final long INNA = 2L;
	private static final long READER = 3L;
	private static final long STRANGER = 4L;

	private final TicketsTestbed testbed = new TicketsTestbed();
	private final RecordingReplies replies = new RecordingReplies();
	private final PluginCollection<OpenerDetail> details = new PluginCollection<>(OpenerDetail.class);
	private TicketEntity ticket;
	private ManageAction manage;

	@BeforeEach
	void setUp() {
		InMemoryPanelService panels = testbed.getPanels();
		testbed.getConversations().open(TicketConversations.PURPOSE, Map.of(MARA, TicketConversations.OPENER), ConversationOptions.none())
				.join();
		TicketConversations tickets = testbed.getTickets();
		ManagedTicket managed = new ManagedTicket(testbed.getRepository(), tickets, new TicketRights(testbed.getAccess()), replies);
		OpenerDetails openerDetails = new OpenerDetails(details, testbed.getTexts());
		manage = new ManageAction(managed, panels, testbed.getTopics(), openerDetails, testbed.getTexts(), new PlainEmbeds());

		ticket = testbed.getRepository().save(new TicketEntity(THREAD, "socialismus", "help", Set.of(MARA), Instant.EPOCH));
		tickets.keepAccess(ticket);
		testbed.getAccess().grant(THREAD, INNA, AccessLevel.WRITE);
		testbed.getAccess().grant(THREAD, READER, AccessLevel.READ);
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

		assertEquals(List.of(), testbed.getPanels().getReplies());
		assertEquals(List.of("warning tickets.ticket.panel.denied"), replies.recorded());
	}

	@Test
	void underAClosedTicket_ItsOpenerMayReopenIt() {
		ticket.setClosure(new TicketClosure(Instant.EPOCH, "solved"));

		assertEquals(List.of("reopen"), shownTo(MARA));
	}

	@Test
	void whatPluginsKnowOfTheOpeners_IsShownToHelpersAlone() {
		details.register("accounts", List.of(new Known("accounts.name", Map.of(MARA, "mara_plays"))));
		details.register("orders", List.of(new Known("orders.name", Map.of(INNA, "3"))));

		assertEquals(List.of("accounts.name: <@" + MARA + "> mara_plays"), detailsShownTo(INNA));
		assertEquals(List.of(), detailsShownTo(MARA));
		assertEquals(List.of(), detailsShownTo(READER));
	}

	private List<String> detailsShownTo(long member) {
		manage.manage(context(member));

		return ((PanelDrawing) testbed.getPanels().getReplies().getLast().getContent()).draw().stream()
				.flatMap(embed -> embed.getFields().stream())
				.map(field -> field.getName() + ": " + field.getValue())
				.toList();
	}

	private List<String> shownTo(long member) {
		manage.manage(context(member));

		return testbed.getPanels().getReplies().getLast().getControls().stream().map(ManageActionTest::action).toList();
	}

	private ActionContext context(long member) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(member);
		Fluctlight fluctlight = Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build();

		return new ActionContext(fluctlight, mock(IReplyCallback.class), testbed.getChannel(), null, null);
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

	/**
	 * A plugin's detail, known of some members.
	 */
	@RequiredArgsConstructor
	private static final class Known implements OpenerDetail {
		private final String name;
		private final Map<Long, String> values;

		@Override
		public @NotNull Message name() {
			return Message.of(name);
		}

		@Override
		public @NotNull Optional<String> value(long opener, @NotNull Fluctlight reader) {
			return Optional.ofNullable(values.get(opener));
		}
	}
}
