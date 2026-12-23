package me.whereareiam.yui.interests.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

/**
 * One item of a group, which a member may pick; its name and description are texts of
 * {@code messages/<locale>/groups/<group>.yml}.
 */
@Getter
public class Item {
	/**
	 * Where the item lives, linked in {@code /interests}; without one, its name is not a link.
	 */
	private final @Nullable String link;

	@JsonCreator
	public Item(@JsonProperty("link") @Nullable String link) {
		this.link = link;
	}
}
