package me.whereareiam.yui.interests.picker;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * The state of a member's picker: what they picked, as saved, the groups shown to them, and the pick of one group made
 * on a page and not saved yet.
 */
@Getter
public final class Picks {
	private final long member;
	private @NotNull Set<String> picked;
	private @NotNull List<String> shown;
	private @Nullable String group;
	private @NotNull List<String> chosen = List.of();

	/**
	 * @param member the member's user id
	 * @param picked every item they picked, those of hidden groups included
	 * @param shown  the groups shown to them, in the order they are asked
	 */
	public Picks(long member, @NotNull Set<String> picked, @NotNull List<String> shown) {
		this.member = member;
		this.picked = Set.copyOf(picked);
		this.shown = List.copyOf(shown);
	}

	/**
	 * The member chose these items in a group's menu, to be saved.
	 */
	void choose(@NotNull String group, @NotNull List<String> items) {
		this.group = group;
		this.chosen = List.copyOf(items);
	}

	/**
	 * Takes what was saved and the groups that follow from it; nothing waits to be saved any more.
	 */
	void saved(@NotNull Set<String> picked, @NotNull List<String> shown) {
		this.picked = Set.copyOf(picked);
		this.shown = List.copyOf(shown);
		this.group = null;
		this.chosen = List.of();
	}
}
