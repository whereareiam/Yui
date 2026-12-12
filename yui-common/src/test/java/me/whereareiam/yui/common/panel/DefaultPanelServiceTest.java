package me.whereareiam.yui.common.panel;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.action.RecordingActionService;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.PanelMessage;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelTexts;
import me.whereareiam.yui.api.persistence.core.InMemoryPanelPersistence;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.common.panel.draw.PanelRenderer;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.junit.jupiter.api.Test;
import org.threeten.extra.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Keeps panels and shows them in replies: controls bound where they are written, the translate button last, a panel's
 * controls let go when it is replaced, dropped or its plugin stops, and found again from the message and the key, or
 * from a reply's key while the reply is shown.
 */
class DefaultPanelServiceTest {
	private static final String PLACE = "panels/server: guide";
	private static final long MESSAGE = 7L;

	private final RecordingActionService actions = new RecordingActionService();
	private final InMemoryPanelPersistence persistence = new InMemoryPanelPersistence();
	private final MutableClock clock = MutableClock.of(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);
	private final PanelRenderer renderer = new PanelRenderer(new KeyTextService(), new PlainEmbeds(), new IdleInteractionService());
	// Yui sees no channel, so a panel is kept and never sent.
	private final DefaultPanelService panels = new DefaultPanelService(
			new PanelPublisher(new FixedHomeGuild(null), persistence, renderer), actions, persistence, new PanelViews(renderer, clock)
	);

	@Test
	void keep_BindsEachControlWhereThePanelIsWritten_ThenTranslate() {
		panels.keep(panel("guide", 2, true), PLACE, "buttons");

		assertEquals(List.of(PLACE + ".buttons[0]", PLACE + ".buttons[1]", PLACE + ".buttons[2]"),
				actions.getBindings().stream().map(RecordingActionService.Recorded::getPlace).toList());
		assertEquals(DefaultPanelService.TRANSLATE, actions.getBindings().getLast().getControl().getAction());
	}

	@Test
	void keep_LetsGoOfTheControlsOfThePanelItReplaces() {
		panels.keep(panel("guide", 1, false));
		panels.keep(panel("guide", 1, false));

		assertTrue(actions.getBindings().getFirst().isClosed());
	}

	@Test
	void drop_LetsGoOfItsControls() {
		panels.keep(panel("guide", 1, false));
		panels.drop("guide");

		assertTrue(actions.getBindings().getFirst().isClosed());
		assertTrue(panels.panels().isEmpty());
	}

	@Test
	void keep_RefusesMoreRowsThanAMessageHolds() {
		Panel.PanelBuilder crowded = panel("guide", 1, false).toBuilder();
		IntStream.range(0, Panel.MAX_ROWS).forEach(index -> crowded.control(menu()));

		Panel panel = crowded.build();

		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> panels.keep(panel, PLACE, "buttons"));

		assertTrue(refused.getMessage().startsWith(PLACE + ".buttons"), refused.getMessage());
		assertTrue(actions.getBindings().isEmpty());
	}

	@Test
	void control_IsFoundByItsMessageAndKey() {
		panels.keep(panel("guide", 2, false));
		persistence.save(new PanelMessage("guide", 1L, MESSAGE, null));

		assertSame(actions.getBindings().get(1), panels.control(MESSAGE, "1").orElseThrow());
		assertTrue(panels.control(MESSAGE, "3").isEmpty());
		assertTrue(panels.control(MESSAGE + 1, "1").isEmpty());
	}

	@Test
	void release_LetsGoOfThePanelsOfOnePlugin() {
		panels.keep(panel("tickets:ticket-1", 1, false));
		panels.keep(panel("guide", 1, false));

		panels.release("tickets");

		assertEquals(List.of("guide"), panels.panels().stream().map(Panel::getId).toList());
		assertTrue(actions.getBindings().getFirst().isClosed());
	}

	@Test
	void keep_HoldsPanelsByTheHundred() {
		IntStream.range(0, 500).forEach(ticket -> panels.keep(panel("tickets:ticket-" + ticket, 2, false)));
		persistence.save(new PanelMessage("tickets:ticket-321", 1L, MESSAGE, null));

		assertEquals(500, panels.panels().size());
		assertSame(actions.getBindings().get(321 * 2 + 1), panels.control(MESSAGE, "1").orElseThrow());
	}

	@Test
	void reply_ShowsThePanelOnlyToTheMember_ItsControlsFoundByTheReplysKey() {
		IReplyCallback interaction = mock(IReplyCallback.class);
		ReplyCallbackAction reply = mock(ReplyCallbackAction.class);
		List<MessageCreateData> sent = new ArrayList<>();
		when(interaction.reply(any(MessageCreateData.class))).thenAnswer(call -> {
			sent.add(call.getArgument(0));
			return reply;
		});
		when(reply.setEphemeral(true)).thenReturn(reply);

		panels.reply(interaction, member(), panel("tickets:manage", 1, true));

		String key = keyOf(sent.getFirst());
		ActionBinding control = panels.control(0, key).orElseThrow();
		assertEquals(1, actions.getBindings().size());
		assertSame(actions.getBindings().getFirst(), control);

		clock.add(Duration.ofMinutes(16));
		panels.reply(interaction, member(), panel("tickets:manage", 1, false));

		assertTrue(panels.control(0, key).isEmpty());
		assertTrue(actions.getBindings().getFirst().isClosed());
	}

	private static String keyOf(MessageCreateData message) {
		String id = message.getComponents().getFirst().asActionRow().getButtons().getFirst().getCustomId();

		return id.substring(id.indexOf('#') + 1);
	}

	private static Panel panel(String id, int buttons, boolean translate) {
		return Panel.builder()
				.id(id)
				.channel(1L)
				.content(PanelTexts.builder()
						.title(Message.of("title"))
						.description(Message.of("description"))
						.translate(translate)
						.build())
				.controls(IntStream.range(0, buttons).<ActionControl>mapToObj(DefaultPanelServiceTest::button).toList())
				.build();
	}

	private static ActionButton button(int index) {
		return ActionButton.builder().action("tickets:open").label(Message.of("label-" + index)).build();
	}

	private static ActionMenu menu() {
		return ActionMenu.builder().action("tickets:limit").input("limit").option(new ActionMenu.Option("2", Message.of("two"))).build();
	}

	private static Fluctlight member() {
		return Fluctlight.builder().user(mock(User.class)).primaryLanguage(DiscordLocale.ENGLISH_US).build();
	}
}
