package me.whereareiam.yui.api.action;

import lombok.Value;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.components.ModalTopLevelComponent;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.callbacks.IModalCallback;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.interactions.components.ComponentInteraction;
import net.dv8tion.jda.api.interactions.modals.ModalInteraction;
import net.dv8tion.jda.api.modals.Modal;
import net.dv8tion.jda.api.requests.restaction.interactions.ModalCallbackAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * Where an action was set off: the member who did, the interaction to answer, for example with a reply only they see
 * or a dialog, and the channel and message it came from. Set off by a control, the action may answer with a form
 * ({@link #openForm}); its values come back to the same action on a second run, in its input by their fields' ids.
 *
 * <pre>{@code
 * @Action("close")
 * public void close(ActionContext context, CloseTicket input) {
 *     if (input.getReason() == null) {
 *         context.openForm(texts.resolve(MESSAGES.close().title(), context.getMember()),
 *                 List.of(Label.of("Reason", TextInput.create("reason", TextInputStyle.PARAGRAPH).build()))).queue();
 *         return;
 *     }
 *     tickets.close(context.getChannel(), input.getReason());
 * }
 * }</pre>
 */
@Value
public class ActionContext {
	/**
	 * The member who set it off.
	 */
	@NotNull Fluctlight member;

	/**
	 * What the action answers.
	 */
	@NotNull IReplyCallback interaction;

	/**
	 * The channel it was set off in.
	 */
	@NotNull MessageChannel channel;

	/**
	 * The message it came from, such as the panel whose button was pressed; {@code null} when there is none.
	 */
	@Nullable Message message;

	/**
	 * The id of the form this run may open, whose values come back to the action; {@code null} when it cannot open one,
	 * such as on the run a form's values set off.
	 */
	@Nullable String form;

	/**
	 * @param member      the member who pressed a button or used a menu
	 * @param interaction the button's or menu's interaction
	 * @return the context of an action the component sets off, which opens no form
	 */
	public static @NotNull ActionContext of(@NotNull Fluctlight member, @NotNull ComponentInteraction interaction) {
		return new ActionContext(member, interaction, interaction.getMessageChannel(), interaction.getMessage(), null);
	}

	/**
	 * @param member      the member who pressed a button or used a menu
	 * @param interaction the button's or menu's interaction
	 * @param form        the id of a form whose values come back to the action
	 * @return the context of an action the component sets off, which may answer with that form
	 */
	public static @NotNull ActionContext of(
			@NotNull Fluctlight member,
			@NotNull ComponentInteraction interaction,
			@NotNull String form
	) {
		return new ActionContext(member, interaction, interaction.getMessageChannel(), interaction.getMessage(), form);
	}

	/**
	 * @param member     the member who sent a form
	 * @param submission the form's interaction
	 * @return the context of the run the form's values set off
	 */
	public static @NotNull ActionContext of(@NotNull Fluctlight member, @NotNull ModalInteraction submission) {
		return new ActionContext(member, submission, submission.getMessageChannel(), submission.getMessage(), null);
	}

	/**
	 * @return whether this run may answer with a form
	 */
	public boolean canOpenForm() {
		return form != null && interaction instanceof IModalCallback;
	}

	/**
	 * Answers with a form, whose values come back to this action when the member sends it: in its input, by the ids of
	 * the form's fields, beside the control's own input.
	 *
	 * @param title      the form's title
	 * @param components its fields, such as labelled text inputs
	 * @return the answer, to queue
	 * @throws IllegalStateException when this run cannot open a form, see {@link #canOpenForm()}
	 */
	public @NotNull ModalCallbackAction openForm(
			@NotNull String title,
			@NotNull Collection<? extends ModalTopLevelComponent> components
	) {
		if (form == null || !(interaction instanceof IModalCallback modals))
			throw new IllegalStateException("This run of the action cannot open a form, such as one a form's values set off");

		return modals.replyModal(Modal.create(form, title).addComponents(components).build());
	}
}
