package me.whereareiam.yui.common.action;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * A button bound by {@link DefaultActionService}: its requirements' place once it was checked.
 */
@RequiredArgsConstructor
final class CheckedBinding implements ActionBinding {
	@Getter
	private final @NotNull String place;

	@Getter
	private final @NotNull ActionButton button;

	private final @NotNull ActionRunner runner;
	private final CompletableFuture<Void> checked = new CompletableFuture<>();
	private volatile @Nullable DeferredPlace requires;
	private volatile boolean closed;

	@Override
	public @NotNull Message label() {
		return runner.label(button);
	}

	@Override
	public @NotNull CompletionStage<Void> checked() {
		return checked.minimalCompletionStage();
	}

	@Override
	public void run(@NotNull ActionContext context) {
		runner.run(this, context);
	}

	/**
	 * @return its requirements' place, empty until it was checked or once it is closed
	 */
	@NotNull Optional<DeferredPlace> requires() {
		return closed ? Optional.empty() : Optional.ofNullable(requires);
	}

	void checked(@NotNull DeferredPlace place) {
		if (closed) {
			place.close();
			return;
		}

		requires = place;
		checked.complete(null);
	}

	void failed(@NotNull IllegalArgumentException problem) {
		checked.completeExceptionally(problem);
	}

	@Override
	public void close() {
		closed = true;
		DeferredPlace place = requires;
		if (place != null) place.close();
	}
}
