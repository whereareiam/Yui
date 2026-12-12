package me.whereareiam.yui.api.dialog;

import lombok.Builder;
import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * A question with one answer, asked before something that cannot be taken back: a {@link Dialog} without pages, which
 * shows its title and text with a confirm button and Cancel, in a reply only its user sees and only they may use.
 * {@link DialogService#confirm} asks it.
 *
 * <pre>{@code
 * dialogs.confirm(interaction.getReplyCallback(), member, Confirmation.builder()
 *         .title(texts.resolve(MESSAGES.confirmation().title(), member))
 *         .text(texts.resolve(MESSAGES.confirmation().description(), member))
 *         .onConfirm(() -> reload().thenApply(done -> texts.resolve(MESSAGES.success(), member)))
 *         .build());
 * }</pre>
 */
@Value
@Builder
public class Confirmation {
	/**
	 * What is asked, in the user's language.
	 */
	@NotNull String title;

	/**
	 * What confirming does, in the user's language.
	 */
	@NotNull String text;

	/**
	 * The label of the confirm button; null for Yui's {@code Confirm} in the user's language.
	 */
	@Nullable String confirmLabel;

	/**
	 * Does what was asked, once the user confirmed: completes with what the user reads afterwards, or fails with what
	 * went wrong, which the user reads above the question to try again or cancel.
	 */
	@NotNull Supplier<CompletableFuture<String>> onConfirm;
}
