package me.whereareiam.yui.common.authority.review;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.common.authority.pending.ChannelsMessages;
import me.whereareiam.yui.common.authority.pending.GeneratedChannelsMessages;
import me.whereareiam.yui.common.authority.pending.Pending;
import me.whereareiam.yui.common.authority.pending.PendingLines;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * The waiting changes, one page each, where an operator confirms, declines or leaves each for later; the preview lists
 * what they decided, and applying carries it out.
 */
@RequiredArgsConstructor
class PendingDialog implements Dialog<Map<Pending, Decision>> {
	private static final ChannelsMessages.Pending MESSAGES = new GeneratedChannelsMessages().pending();

	private final @NotNull List<Pending> waiting;
	private final @NotNull Decide decide;
	private final @NotNull PendingLines lines;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@Override
	public @NotNull Map<Pending, Decision> start() {
		Map<Pending, Decision> state = new LinkedHashMap<>();
		waiting.forEach(change -> state.put(change, Decision.LATER));

		return state;
	}

	@Override
	public @NotNull List<DialogPage<Map<Pending, Decision>>> pages() {
		return waiting.stream().<DialogPage<Map<Pending, Decision>>>map(Page::new).toList();
	}

	@Override
	public @NotNull MessageEmbed preview(@NotNull Map<Pending, Decision> state, @NotNull Fluctlight user) {
		String decided = state.entrySet().stream()
				.filter(decision -> decision.getValue() != Decision.LATER)
				.map(decision -> {
					String change = lines.line(decision.getKey(), user.getPrimaryLanguage());
					return texts.resolve(decision.getValue() == Decision.CONFIRM
							? MESSAGES.preview().confirmed(change)
							: MESSAGES.preview().declined(change), user);
				})
				.collect(Collectors.joining("\n"));

		return embeds.info()
				.setTitle(texts.resolve(MESSAGES.preview().title(), user))
				.setDescription(decided.isEmpty() ? texts.resolve(MESSAGES.preview().nothing(), user) : decided)
				.build();
	}

	@Override
	public @NotNull String confirmLabel(@NotNull Map<Pending, Decision> state, @NotNull Fluctlight user) {
		return texts.resolve(MESSAGES.preview().apply(), user);
	}

	@Override
	public @NotNull CompletableFuture<String> confirm(@NotNull Map<Pending, Decision> state, @NotNull Fluctlight user) {
		return decide.apply(state, user.getUser().getName())
				.thenApply(count -> texts.resolve(MESSAGES.applied(count), user));
	}

	/**
	 * One waiting change, with Confirm, Decline and Decide later.
	 */
	@RequiredArgsConstructor
	private final class Page implements DialogPage<Map<Pending, Decision>> {
		private final @NotNull Pending change;

		@Override
		public @NotNull MessageEmbed show(@NotNull Map<Pending, Decision> state, @NotNull Fluctlight user) {
			return switch (change) {
				case Pending.Deletion deletion -> embeds.warning()
						.setTitle(texts.resolve(MESSAGES.deletion().title(deletion.getName()), user))
						.setDescription(texts.resolve(MESSAGES.deletion().description(), user))
						.build();
				case Pending.RoleDeletion deletion -> embeds.warning()
						.setTitle(texts.resolve(MESSAGES.roleDeletion().title(deletion.getName()), user))
						.setDescription(texts.resolve(MESSAGES.roleDeletion().description(), user))
						.build();
				case Pending.Take take -> embeds.warning()
						.setTitle(texts.resolve(MESSAGES.take().title(take.getName(), take.getMembers().size()), user))
						.setDescription(texts.resolve(MESSAGES.take().description(), user))
						.build();
			};
		}

		@Override
		public @NotNull List<SelectOption> choices(@NotNull Map<Pending, Decision> state, @NotNull Fluctlight user) {
			Decision chosen = state.get(change);
			return List.of(
					option(Decision.CONFIRM, texts.resolve(MESSAGES.choice().confirm(), user), chosen),
					option(Decision.DECLINE, texts.resolve(MESSAGES.choice().decline(), user), chosen),
					option(Decision.LATER, texts.resolve(MESSAGES.choice().later(), user), chosen)
			);
		}

		@Override
		public void chosen(@NotNull Map<Pending, Decision> state, @NotNull List<String> values) {
			Decision.of(values.getFirst()).ifPresent(decision -> state.put(change, decision));
		}

		private static SelectOption option(Decision decision, String label, Decision chosen) {
			return SelectOption.of(label, decision.getValue()).withDefault(decision == chosen);
		}
	}

	/**
	 * Carries out the decisions, such as {@link PendingDecisions#apply}.
	 */
	@FunctionalInterface
	interface Decide {
		/**
		 * @param decisions what was decided, by change
		 * @param confirmer who decided
		 * @return completes with how many decisions were carried out
		 */
		@NotNull CompletableFuture<Integer> apply(@NotNull Map<Pending, Decision> decisions, @NotNull String confirmer);
	}
}
