package me.whereareiam.yui.common.dialog;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/dialogs.yml}: what Yui adds to every dialog, around the pages its owner writes.
 */
@Messages("dialogs")
public interface DialogMessages {
	@Default("Step {step} of {steps}")
	@NotNull Message step(int step, int steps);

	@Default("Preview: only you see this until you confirm.")
	@NotNull Message preview();

	@Default("Fill in")
	@NotNull Message fill();

	@Default("Done")
	@NotNull Message done();

	@Default("Cancelled")
	@NotNull Message cancelled();

	@NotNull Ended ended();

	@NotNull Failed failed();

	interface Ended {
		@Default("Dialog ended")
		@NotNull Message title();

		@Default("It was cancelled, or left for too long. Start it again with its command.")
		@NotNull Message description();
	}

	interface Failed {
		@Default("That did not work")
		@NotNull Message title();

		@Default("{reason}")
		@NotNull Message description(@NotNull String reason);
	}
}
