package me.whereareiam.yui.interests.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

/**
 * One topic of {@code topics.yml}; its name and description are texts of {@code messages/<locale>/topics.yml}.
 */
@Getter
public class Topic {
	/**
	 * The id of the role a member who picked the topic holds, written {@code role:}; without one, picking it gives no
	 * role.
	 */
	private final @Nullable String roleId;

	@JsonCreator
	public Topic(@JsonProperty("role") @Nullable String roleId) {
		this.roleId = roleId;
	}
}
