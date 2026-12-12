package me.whereareiam.yui.common.service.interaction;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/interactions.yml}: what Yui says about buttons and menus themselves, whoever made them.
 */
@Messages("interactions")
public interface InteractionMessages {
	/**
	 * The one refusal of a button or menu that someone else used than the one it is for.
	 */
	@Default("Only the member this is for can use it.")
	@NotNull Message refused();
}
