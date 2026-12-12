package me.whereareiam.yui.api.action;

import lombok.Getter;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * Binds every button at once, as after Yui started, and remembers its bindings: where each was bound, whether it was
 * closed and the presses it ran, for tests of whoever shows buttons and reads no action. A label is the button's own
 * when it has one, else its action's.
 */
@Getter
public final class RecordingActionService implements ActionService {
	private final List<Recorded> bindings = new ArrayList<>();

	@Override
	public @NotNull ActionBinding bind(@NotNull String place, @NotNull ActionButton button) {
		Recorded binding = new Recorded(place, button);
		bindings.add(binding);

		return binding;
	}

	/**
	 * A button bound by {@link RecordingActionService}.
	 */
	@Getter
	public static final class Recorded implements ActionBinding {
		private final @NotNull String place;
		private final @NotNull ActionButton button;
		private final List<ActionContext> presses = new ArrayList<>();
		private boolean closed;

		private Recorded(@NotNull String place, @NotNull ActionButton button) {
			this.place = place;
			this.button = button;
		}

		@Override
		public @NotNull Message label() {
			return button.getLabel() != null ? button.getLabel() : Message.of(button.getAction() + ".label");
		}

		@Override
		public @NotNull CompletionStage<Void> checked() {
			return CompletableFuture.completedFuture(null);
		}

		@Override
		public void run(@NotNull ActionContext context) {
			presses.add(context);
		}

		@Override
		public void close() {
			closed = true;
		}
	}
}
