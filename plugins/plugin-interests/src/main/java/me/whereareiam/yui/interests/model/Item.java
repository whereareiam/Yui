package me.whereareiam.yui.interests.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import org.jetbrains.annotations.Nullable;

/**
 * One item of a group, which a member may pick; its name and description are texts of
 * {@code messages/<locale>/groups/<group>.yml}.
 */
@Getter
public class Item {
	/**
	 * The role a member holds while the item is picked and its group is shown, an Atlas name or an id; without one,
	 * picking it gives no role.
	 */
	private final @Nullable RoleRef role;

	/**
	 * Where the item lives, linked in {@code /interests}; without one, its name is not a link.
	 */
	private final @Nullable String link;

	@JsonCreator
	public Item(@JsonProperty("role") @Nullable RoleRef role, @JsonProperty("link") @Nullable String link) {
		this.role = role;
		this.link = link;
	}
}
