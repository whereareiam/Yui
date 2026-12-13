package me.whereareiam.yui.common.dialog;

import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.dialog.HostedDialog;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.scheduler.ManualScheduler;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.common.dialog.session.DialogKind;
import me.whereareiam.yui.common.dialog.session.DialogSessions;
import me.whereareiam.yui.common.dialog.session.RunningDialog;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.InteractionHook;
import net.dv8tion.jda.api.interactions.callbacks.IMessageEditCallback;
import net.dv8tion.jda.api.utils.messages.MessageEditBuilder;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A hosted dialog saves an answer before it is drawn again, and draws the page the saved answers lead to; a failure
 * to save stays above the page; Done ends it and shows what its owner says.
 */
class DialogAnswersTest {
	private final IdleInteractionService interactions = new IdleInteractionService();
	private final KeyTextService texts = new KeyTextService();
	private DialogSessions sessions;
	private DialogAnswers answers;
	private Fluctlight user;

	@BeforeEach
	void setUp() {
		User discord = mock(User.class);
		when(discord.getIdLong()).thenReturn(42L);
		user = Fluctlight.builder().user(discord).primaryLanguage(DiscordLocale.ENGLISH_US).build();
		sessions = new DialogSessions(interactions, new ManualScheduler(Clock.systemUTC()), Clock.systemUTC());
		answers = new DialogAnswers(sessions, new DialogView(interactions, sessions, texts, new PlainEmbeds()));
	}

	@Test
	void anAnswer_IsSavedBeforeThePageIsDrawnAgain_FromWhatSavingLeft() {
		Shop shop = new Shop(CompletableFuture.completedFuture(null));
		RunningDialog<Cart> running = sessions.open(new DialogKind.Hosted<>(shop), user);
		IMessageEditCallback event = mock(IMessageEditCallback.class, RETURNS_DEEP_STUBS);

		running.getState().chosen = "tea";
		answers.answered(event, running);

		assertEquals(List.of("tea"), shop.saved);
		verify(event).deferEdit();
		verify(event, never()).editMessage(any(MessageEditData.class));
		assertEquals(1, running.getPage(), "saving the pick left out the page it was made on");
		assertEquals("Size?", drawn(event.getHook()).getEmbeds().getFirst().getDescription());
	}

	@Test
	void aFailureToSave_StaysAboveThePage() {
		Shop shop = new Shop(CompletableFuture.failedFuture(new IllegalStateException("The shop is closed")));
		RunningDialog<Cart> running = sessions.open(new DialogKind.Hosted<>(shop), user);
		IMessageEditCallback event = mock(IMessageEditCallback.class, RETURNS_DEEP_STUBS);

		answers.answered(event, running);

		assertTrue(drawn(event.getHook()).getContent().contains("The shop is closed"));
		assertEquals(0, running.getPage());
	}

	@Test
	void done_EndsTheDialog_AndShowsWhatItsOwnerSays() {
		Shop shop = new Shop(CompletableFuture.completedFuture(null));
		RunningDialog<Cart> running = sessions.open(new DialogKind.Hosted<>(shop), user);
		IMessageEditCallback event = mock(IMessageEditCallback.class, RETURNS_DEEP_STUBS);

		answers.done(event, running, new DialogKind.Hosted<>(shop));

		assertEquals("Thanks", drawn(event.getHook()).getContent());
		assertTrue(sessions.of(running.getId()).isEmpty());
	}

	private static MessageEditData drawn(InteractionHook hook) {
		ArgumentCaptor<MessageEditData> drawn = ArgumentCaptor.forClass(MessageEditData.class);
		verify(hook).editOriginal(drawn.capture());

		return drawn.getValue();
	}

	/**
	 * What the shop asks: a drink, chosen on the first page, which applies until one is saved.
	 */
	private static final class Cart {
		private String chosen;
		private String saved;
	}

	/**
	 * Saves the chosen drink as its save completes.
	 */
	private static final class Shop implements HostedDialog<Cart> {
		private final CompletableFuture<Void> outcome;
		private final List<String> saved = new ArrayList<>();

		private Shop(CompletableFuture<Void> outcome) {
			this.outcome = outcome;
		}

		@Override
		public @NotNull Cart start() {
			return new Cart();
		}

		@Override
		public @NotNull List<DialogPage<Cart>> pages() {
			return List.of(new Page("Drink?", true), new Page("Size?", false));
		}

		@Override
		public @NotNull CompletableFuture<Void> save(@NotNull Cart state, @NotNull Fluctlight user) {
			return outcome.thenRun(() -> {
				saved.add(state.chosen);
				state.saved = state.chosen;
			});
		}

		@Override
		public @NotNull CompletableFuture<Optional<MessageEditData>> done(@NotNull Cart state, @NotNull Fluctlight user) {
			return CompletableFuture.completedFuture(Optional.of(new MessageEditBuilder().setContent("Thanks").build()));
		}
	}

	/**
	 * A page that applies before a drink is saved, or after.
	 */
	private record Page(String question, boolean before) implements DialogPage<Cart> {
		@Override
		public @NotNull MessageEmbed show(@NotNull Cart state, @NotNull Fluctlight user) {
			return new EmbedBuilder().setDescription(question).build();
		}

		@Override
		public boolean applies(@NotNull Cart state) {
			return before == (state.saved == null);
		}
	}
}
