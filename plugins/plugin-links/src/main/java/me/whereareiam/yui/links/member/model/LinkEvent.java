package me.whereareiam.yui.links.member.model;

import me.whereareiam.yui.links.api.model.LinkTarget;
import org.jetbrains.annotations.NotNull;

/**
 * Something Links heard about a target's links, for the parts of the plugin it concerns.
 */
public sealed interface LinkEvent {
	/**
	 * @return what is linked
	 */
	@NotNull LinkTarget target();

	/**
	 * A member linked an account just now.
	 */
	record Linked(@NotNull LinkTarget target, long member) implements LinkEvent {
	}

	/**
	 * All links of the target were told, and who is linked is known.
	 */
	record Listed(@NotNull LinkTarget target) implements LinkEvent {
	}
}
