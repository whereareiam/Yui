package me.whereareiam.yui.api.action;

import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletionStage;

/**
 * A button or menu bound to its action by {@link ActionService#bind}: kept by whoever shows the control, for as long as
 * it shows it, and run when the control is used. Closing it lets go of its requirements.
 *
 * <pre>{@code
 * ActionBinding binding = actions.bind("panels/server: guide.buttons[0]", button);
 * binding.checked().thenRun(() -> show(texts.resolve(binding.label())));
 * binding.run(ActionContext.of(member, event));
 * }</pre>
 */
public interface ActionBinding extends AutoCloseable {
	/**
	 * @return where the control is written, as its problems name it
	 */
	@NotNull String getPlace();

	/**
	 * @return the button or menu
	 */
	@NotNull ActionControl getControl();

	/**
	 * @return the control's own label when its text is written, else the action's
	 */
	@NotNull Message label();

	/**
	 * Completes once the action was found and the control's input and requirements were read: at once after Yui
	 * started, and once every plugin started for a control bound while Yui starts. Show the control only then.
	 *
	 * @return when the control may be shown
	 */
	@NotNull CompletionStage<Void> checked();

	/**
	 * Runs the action of the used control: checks the control's requirements with the member, then calls the action
	 * with its input; a menu adds the value of the option chosen in the context's interaction. A failed requirement, a
	 * refusal of the action, an action that is not offered now, an option the menu no longer has, or an action that
	 * fails is answered in a reply only the member sees.
	 *
	 * @param context where it was used
	 */
	void run(@NotNull ActionContext context);

	@Override
	void close();
}
