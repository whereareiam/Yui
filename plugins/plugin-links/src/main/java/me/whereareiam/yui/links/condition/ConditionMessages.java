package me.whereareiam.yui.links.condition;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code conditions} of {@code messages/<locale>.yml}: why a condition of Links refuses a member.
 */
@Messages("links.conditions")
public interface ConditionMessages {
	@NotNull Linked linked();

	/**
	 * {@code links:linked}.
	 */
	interface Linked {
		/**
		 * The member has no account linked.
		 */
		@Default("Link your account first.")
		@NotNull Message notLinked();
	}
}
