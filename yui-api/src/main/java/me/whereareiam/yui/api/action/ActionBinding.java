package me.whereareiam.yui.api.action;

import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletionStage;

/**
 * A button bound to its action by {@link ActionService#bind}: kept by whoever shows the button, for as long as it
 * shows it, and run when the button is pressed. Closing it lets go of its requirements.
 */
public interface ActionBinding extends AutoCloseable {
	/**
	 * @return where the button is written, as its problems name it
	 */
	@NotNull String getPlace();

	/**
	 * @return the button
	 */
	@NotNull ActionButton getButton();

	/**
	 * @return the button's own label when its text is written, else the action's
	 */
	@NotNull Message label();

	/**
	 * Completes once the action was found and the button's input and requirements were read: at once after Yui started,
	 * and once every plugin started for a button bound while Yui starts. Show the button only then.
	 *
	 * @return when the button may be shown
	 */
	@NotNull CompletionStage<Void> checked();

	/**
	 * Runs the action of the pressed button: checks the button's requirements with the member, then calls the action
	 * with its input. A failed requirement, a refusal of the action, an action that is not offered now or one that
	 * fails is answered in a reply only the member sees.
	 *
	 * @param context where it was pressed
	 */
	void run(@NotNull ActionContext context);

	@Override
	void close();
}
