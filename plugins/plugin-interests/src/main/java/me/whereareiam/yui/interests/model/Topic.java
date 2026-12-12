package me.whereareiam.yui.interests.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import org.jetbrains.annotations.Nullable;

/**
 * One topic of {@code topics.yml}; its name and description are texts of {@code messages/<locale>/topics.yml}.
 */
@Getter
public class Topic {
	/**
	 * The role a member who picked the topic holds, an Atlas name or an id; without one, picking it gives no role.
	 */
	private final @Nullable RoleRef role;

	@JsonCreator
	public Topic(@JsonProperty("role") @Nullable RoleRef role) {
		this.role = role;
	}
}
