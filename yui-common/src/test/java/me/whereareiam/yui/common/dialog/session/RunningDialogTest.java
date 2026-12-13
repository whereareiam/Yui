package me.whereareiam.yui.common.dialog.session;

import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.dialog.HostedDialog;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * A dialog's way through its pages: Next waits for the page to be complete, Back stops at the first page, pages that do
 * not apply are passed over, and after the last page comes the preview; a hosted dialog stays on its last page, and
 * moves off a page its saved answers leave out.
 */
class RunningDialogTest {
	private final Fluctlight user = Fluctlight.builder()
			.user(mock(User.class))
			.primaryLanguage(DiscordLocale.ENGLISH_US)
			.additionalLanguages(Set.of())
			.build();

	@Test
	void next_WaitsUntilThePageIsComplete() {
		RunningDialog<Answers> running = confirmed(new TwoPages());

		running.next();
		assertEquals(0, running.getPage());

		running.current().orElseThrow().answered(running.getState(), Map.of("name", "Yui"));
		running.next();
		assertEquals(1, running.getPage());
	}

	@Test
	void afterTheLastPage_ComesThePreview() {
		RunningDialog<Answers> running = confirmed(new TwoPages());
		running.getState().name = "Yui";

		running.next();
		running.next();

		assertTrue(running.current().isEmpty());
		assertFalse(running.complete());
	}

	@Test
	void back_StopsAtTheFirstPage() {
		RunningDialog<Answers> running = confirmed(new TwoPages());

		running.back();

		assertTrue(running.first());
		assertEquals(0, running.getPage());
	}

	@Test
	void aPageThatDoesNotApply_IsPassedOverBothWays_AndNotCounted() {
		SkippingDialog dialog = new SkippingDialog();
		RunningDialog<Answers> running = confirmed(dialog);
		running.getState().name = "Yui";

		assertEquals(2, running.count());
		running.next();
		assertEquals(2, running.getPage(), "the second page applies only without a name");
		assertEquals(2, running.number());

		running.back();
		assertEquals(0, running.getPage());
		assertTrue(running.first());
	}

	@Test
	void aFirstPageThatDoesNotApply_IsNotWhereTheDialogStarts() {
		RunningDialog<Answers> running = confirmed(new SkippedStart());

		assertEquals(1, running.getPage());
		assertTrue(running.first());
		assertEquals(1, running.number());
	}

	@Test
	void aHostedDialog_StaysOnItsLastPage() {
		RunningDialog<Answers> running = hosted(new NamePage(), new Last());
		running.getState().name = "Yui";

		running.next();
		assertTrue(running.last());
		running.next();

		assertEquals(1, running.getPage());
		assertTrue(running.current().isPresent());
		assertTrue(running.complete());
	}

	@Test
	void settle_GoesOnFromAPageTheAnswersNowLeaveOut() {
		RunningDialog<Answers> running = hosted(new OnlyWithoutName(), new NamePage());
		assertEquals(0, running.getPage());

		running.getState().name = "Yui";
		running.settle();

		assertEquals(1, running.getPage());
	}

	@Test
	void settle_GoesBackWhenNoPageAfterApplies() {
		RunningDialog<Answers> running = hosted(new Last(), new OnlyWithoutName());
		running.next();
		assertEquals(1, running.getPage());

		running.getState().name = "Yui";
		running.settle();

		assertEquals(0, running.getPage());
	}

	@Test
	void settle_KeepsAPageThatStillApplies() {
		RunningDialog<Answers> running = hosted(new NamePage(), new Last());

		running.settle();

		assertEquals(0, running.getPage());
	}

	private RunningDialog<Answers> confirmed(Dialog<Answers> dialog) {
		return new RunningDialog<>("1", new DialogKind.Confirmed<>(dialog), user, Instant.EPOCH);
	}

	@SafeVarargs
	private RunningDialog<Answers> hosted(DialogPage<Answers>... pages) {
		return new RunningDialog<>("1", new DialogKind.Hosted<>(new Hosted(List.of(pages))), user, Instant.EPOCH);
	}

	/**
	 * What the dialog asks: a name on its first page.
	 */
	private static final class Answers {
		private String name;
	}

	/**
	 * Three pages, of which the second applies only while no name is given.
	 */
	private static final class SkippingDialog implements Dialog<Answers> {
		@Override
		public @NotNull Answers start() {
			return new Answers();
		}

		@Override
		public @NotNull List<DialogPage<Answers>> pages() {
			return List.of(new NamePage(), new OnlyWithoutName(), (state, reader) -> new EmbedBuilder().setDescription("Done").build());
		}

		@Override
		public @NotNull MessageEmbed preview(@NotNull Answers state, @NotNull Fluctlight user) {
			return new EmbedBuilder().setDescription(state.name).build();
		}

		@Override
		public @NotNull String confirmLabel(@NotNull Answers state, @NotNull Fluctlight user) {
			return "Save";
		}

		@Override
		public @NotNull CompletableFuture<String> confirm(@NotNull Answers state, @NotNull Fluctlight user) {
			return CompletableFuture.completedFuture("Saved");
		}
	}

	/**
	 * A dialog whose first page never applies.
	 */
	private static final class SkippedStart implements Dialog<Answers> {
		@Override
		public @NotNull Answers start() {
			return new Answers();
		}

		@Override
		public @NotNull List<DialogPage<Answers>> pages() {
			return List.of(new Never(), new NamePage());
		}

		@Override
		public @NotNull MessageEmbed preview(@NotNull Answers state, @NotNull Fluctlight user) {
			return new EmbedBuilder().setDescription(state.name).build();
		}

		@Override
		public @NotNull String confirmLabel(@NotNull Answers state, @NotNull Fluctlight user) {
			return "Save";
		}

		@Override
		public @NotNull CompletableFuture<String> confirm(@NotNull Answers state, @NotNull Fluctlight user) {
			return CompletableFuture.completedFuture("Saved");
		}
	}

	/**
	 * Applies only while no name is given.
	 */
	private static final class OnlyWithoutName implements DialogPage<Answers> {
		@Override
		public @NotNull MessageEmbed show(@NotNull Answers state, @NotNull Fluctlight user) {
			return new EmbedBuilder().setDescription("No name?").build();
		}

		@Override
		public boolean applies(@NotNull Answers state) {
			return state.name == null;
		}
	}

	/**
	 * Never applies.
	 */
	private static final class Never implements DialogPage<Answers> {
		@Override
		public @NotNull MessageEmbed show(@NotNull Answers state, @NotNull Fluctlight user) {
			return new EmbedBuilder().setDescription("Never").build();
		}

		@Override
		public boolean applies(@NotNull Answers state) {
			return false;
		}
	}

	/**
	 * A page that asks for the name, and one that asks nothing.
	 */
	private static final class TwoPages implements Dialog<Answers> {
		@Override
		public @NotNull Answers start() {
			return new Answers();
		}

		@Override
		public @NotNull List<DialogPage<Answers>> pages() {
			return List.of(new NamePage(), (state, reader) -> new EmbedBuilder().setDescription("Done").build());
		}

		@Override
		public @NotNull MessageEmbed preview(@NotNull Answers state, @NotNull Fluctlight user) {
			return new EmbedBuilder().setDescription(state.name).build();
		}

		@Override
		public @NotNull String confirmLabel(@NotNull Answers state, @NotNull Fluctlight user) {
			return "Save";
		}

		@Override
		public @NotNull CompletableFuture<String> confirm(@NotNull Answers state, @NotNull Fluctlight user) {
			return CompletableFuture.completedFuture("Saved");
		}
	}

	/**
	 * Asks for the name, and lets the user go on once it is given.
	 */
	private static final class NamePage implements DialogPage<Answers> {
		@Override
		public @NotNull MessageEmbed show(@NotNull Answers state, @NotNull Fluctlight user) {
			return new EmbedBuilder().setDescription("Your name?").build();
		}

		@Override
		public void answered(@NotNull Answers state, @NotNull Map<String, String> values) {
			state.name = values.get("name");
		}

		@Override
		public boolean complete(@NotNull Answers state) {
			return state.name != null;
		}
	}

	/**
	 * Asks nothing.
	 */
	private static final class Last implements DialogPage<Answers> {
		@Override
		public @NotNull MessageEmbed show(@NotNull Answers state, @NotNull Fluctlight user) {
			return new EmbedBuilder().setDescription("Done").build();
		}
	}

	/**
	 * A hosted dialog of the given pages, which saves nothing.
	 */
	private record Hosted(List<DialogPage<Answers>> pages) implements HostedDialog<Answers> {
		@Override
		public @NotNull Answers start() {
			return new Answers();
		}

		@Override
		public @NotNull CompletableFuture<Void> save(@NotNull Answers state, @NotNull Fluctlight user) {
			return CompletableFuture.completedFuture(null);
		}

		@Override
		public @NotNull CompletableFuture<Optional<MessageEditData>> done(@NotNull Answers state, @NotNull Fluctlight user) {
			return CompletableFuture.completedFuture(Optional.empty());
		}
	}
}
