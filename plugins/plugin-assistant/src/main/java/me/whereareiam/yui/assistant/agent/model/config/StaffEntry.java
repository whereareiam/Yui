package me.whereareiam.yui.assistant.agent.model.config;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import org.jetbrains.annotations.NotNull;

/**
 * {@code staff} of a help agent: when its knowledge does not cover a question, its answer offers the asker a button
 * that calls the {@code role} into the thread.
 */
@Getter
@Setter
public class StaffEntry {
	/**
	 * The role called, as an Atlas name or an id.
	 */
	private @NotNull RoleRef role = RoleRef.of("");
}
