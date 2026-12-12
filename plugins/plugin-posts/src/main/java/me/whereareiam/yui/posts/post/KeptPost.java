package me.whereareiam.yui.posts.post;

import lombok.Value;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.posts.api.model.Post;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * A post as Posts keeps it: with its buttons bound to their actions, in the post's order.
 */
@Value
class KeptPost implements AutoCloseable {
	@NotNull Post post;

	/**
	 * Its buttons' bindings, in the post's order.
	 */
	@NotNull List<ActionBinding> buttons;

	/**
	 * @param key the key of a pressed button, its place among the post's buttons
	 * @return its binding, empty for a key that names none, such as one of a post since changed
	 */
	@NotNull Optional<ActionBinding> button(@Nullable String key) {
		if (key == null || !key.matches("\\d{1,2}")) return Optional.empty();

		int index = Integer.parseInt(key);

		return index < buttons.size() ? Optional.of(buttons.get(index)) : Optional.empty();
	}

	/**
	 * @return completes once every button was checked and the post may be shown
	 */
	@NotNull CompletableFuture<Void> checked() {
		return CompletableFuture.allOf(buttons.stream()
				.map(button -> button.checked().toCompletableFuture())
				.toArray(CompletableFuture[]::new));
	}

	@Override
	public void close() {
		buttons.forEach(ActionBinding::close);
	}
}
