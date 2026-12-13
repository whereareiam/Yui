package me.whereareiam.yui.common.dialog;

import me.whereareiam.yui.api.dialog.Confirmation;
import me.whereareiam.yui.api.dialog.DialogHandle;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.dialog.HostedDialog;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.common.dialog.session.DialogSessions;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A confirmation asks its question alone, with the confirm button and Cancel, in a reply only its user sees and only
 * they may use; a hosted dialog is placed where its owner says, without Cancel, and its owner may end it.
 */
class DefaultDialogServiceTest {
	private static final long USER = 42L;

	private final IdleInteractionService interactions = new IdleInteractionService();
	private final KeyTextService texts = new KeyTextService();
	private final PlainEmbeds embeds = new PlainEmbeds();
	private Fluctlight user;
	private DefaultDialogService dialogs;

	@BeforeEach
	void setUp() {
		user = Fluctlight.builder().user(user(USER)).primaryLanguage(DiscordLocale.ENGLISH_US).build();
		DialogSessions sessions = new DialogSessions(interactions, new ManualScheduler(Clock.systemUTC()), Clock.systemUTC());
		dialogs = new DefaultDialogService(sessions, new DialogView(interactions, sessions, texts, embeds), texts, embeds);
	}

	@Test
	void confirm_AsksTheQuestionWithConfirmAndCancel() {
		MessageCreateData reply = confirm(Confirmation.builder()
				.title("Reload?")
				.text("Everything reloads.")
				.onConfirm(DefaultDialogServiceTest::done)
				.build());

		MessageEmbed question = reply.getEmbeds().getFirst();
		assertEquals("Reload?", question.getTitle());
		assertEquals("Everything reloads.", question.getDescription());
		assertTrue(reply.getContent().isEmpty());
		assertEquals(List.of("dialog.confirm", "dialog.cancel"), buttons(reply).stream().map(Button::getCustomId).toList());
		assertEquals("words.confirm", buttons(reply).getFirst().getLabel());
	}

	@Test
	void confirm_TakesALabelOfItsOwn() {
		MessageCreateData reply = confirm(Confirmation.builder()
				.title("Clear?")
				.text("…")
				.confirmLabel("Clear")
				.onConfirm(DefaultDialogServiceTest::done)
				.build());

		assertEquals("Clear", buttons(reply).getFirst().getLabel());
	}

	@Test
	void confirm_IsItsUsersAlone() {
		confirm(Confirmation.builder().title("Reload?").text("…").onConfirm(DefaultDialogServiceTest::done).build());

		var check = interactions.getAttributes(clicked("dialog.confirm")).check().orElseThrow();
		assertTrue(check.allows(clicked("dialog.confirm", USER)));
		assertFalse(check.allows(clicked("dialog.confirm", 7L)));
	}

	@Test
	void host_PlacesItsFirstPage_WithBackAndDone_ButNoCancel() {
		List<MessageEditData> placed = new ArrayList<>();

		dialogs.host(message -> {
			placed.add(message);
			return CompletableFuture.completedFuture(null);
		}, user, new OnePage(true));

		List<Button> buttons = placed.getFirst().getComponents().getFirst().asActionRow().getButtons();
		assertEquals(List.of("dialog.back", "dialog.next"), buttons.stream().map(Button::getCustomId).toList());
		assertEquals("dialogs.done", buttons.getLast().getLabel());
		assertTrue(buttons.getFirst().isDisabled());
	}

	@Test
	void host_RefusesADialogWithoutAPageThatApplies() {
		assertThrows(IllegalArgumentException.class,
				() -> dialogs.host(message -> CompletableFuture.completedFuture(null), user, new OnePage(false)));
	}

	@Test
	void host_EndedByItsOwner_StopsItsButtons() {
		DialogHandle handle = dialogs.host(message -> CompletableFuture.completedFuture(null), user, new OnePage(true));
		assertTrue(interactions.getAttributes(clicked("dialog.next")).get(DialogSessions.DIALOG).isPresent());

		handle.end();

		assertTrue(interactions.getAttributes(clicked("dialog.next")).get(DialogSessions.DIALOG).isEmpty());
	}

	@Test
	void host_ThatCouldNotBePlaced_Ends() {
		dialogs.host(message -> CompletableFuture.failedFuture(new IllegalStateException("gone")), user, new OnePage(true));

		assertTrue(interactions.getAttributes(clicked("dialog.next")).get(DialogSessions.DIALOG).isEmpty());
	}

	private MessageCreateData confirm(Confirmation confirmation) {
		IReplyCallback interaction = mock(IReplyCallback.class);
		ArgumentCaptor<MessageCreateData> reply = ArgumentCaptor.forClass(MessageCreateData.class);
		ReplyCallbackAction action = mock(ReplyCallbackAction.class, RETURNS_SELF);
		when(interaction.reply(reply.capture())).thenReturn(action);

		dialogs.confirm(interaction, user, confirmation);

		verify(action).setEphemeral(true);
		return reply.getValue();
	}

	private static List<Button> buttons(MessageCreateData reply) {
		return reply.getComponents().getFirst().asActionRow().getButtons();
	}

	private static CompletableFuture<String> done() {
		return CompletableFuture.completedFuture("Done");
	}

	private static ButtonInteractionEvent clicked(String id) {
		return clicked(id, USER);
	}

	private static ButtonInteractionEvent clicked(String id, long by) {
		User clicker = user(by);
		ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
		when(event.getComponentId()).thenReturn(id);
		when(event.getUser()).thenReturn(clicker);

		return event;
	}

	private static User user(long id) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(id);

		return user;
	}

	/**
	 * A hosted dialog of one page, which applies or not.
	 */
	private record OnePage(boolean applies) implements HostedDialog<Object> {
		@Override
		public @NotNull Object start() {
			return new Object();
		}

		@Override
		public @NotNull List<DialogPage<Object>> pages() {
			return List.of(new DialogPage<>() {
				@Override
				public @NotNull MessageEmbed show(@NotNull Object state, @NotNull Fluctlight user) {
					return new EmbedBuilder().setDescription("Pick").build();
				}

				@Override
				public boolean applies(@NotNull Object state) {
					return applies;
				}
			});
		}

		@Override
		public @NotNull CompletableFuture<Void> save(@NotNull Object state, @NotNull Fluctlight user) {
			return CompletableFuture.completedFuture(null);
		}

		@Override
		public @NotNull CompletableFuture<Optional<MessageEditData>> done(@NotNull Object state, @NotNull Fluctlight user) {
			return CompletableFuture.completedFuture(Optional.empty());
		}
	}
}
