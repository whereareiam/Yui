package me.whereareiam.yui.assistant.model.config.agent;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

/**
 * {@code staff} of a help agent: when its knowledge does not cover a question, its answer offers the asker a button
 * that calls the {@code role} into the thread.
 */
@Getter
@Setter
public class StaffEntry {
	/**
	 * The role called, by id.
	 */
	private @NotNull String role = "";
}
