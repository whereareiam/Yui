package me.whereareiam.yui.api.action;

import lombok.Value;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.interactions.components.ComponentInteraction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Where an action was set off: the member who did, the interaction to answer, for example with a reply only they see
 * or a dialog, and the channel and message it came from.
 *
 * <pre>{@code
 * @Action("open")
 * public void open(ActionContext context, OpenTicket input) {
 *     dialogs.open(context.getInteraction(), context.getMember(), new TicketDialog(input.getTopic()));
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
	 * The message it came from, such as the post whose button was pressed; {@code null} when there is none.
	 */
	@Nullable Message message;

	/**
	 * @param member      the member who pressed a button or used a menu
	 * @param interaction the button's or menu's interaction
	 * @return the context of an action the component sets off
	 */
	public static @NotNull ActionContext of(@NotNull Fluctlight member, @NotNull ComponentInteraction interaction) {
		return new ActionContext(member, interaction, interaction.getMessageChannel(), interaction.getMessage());
	}
}
