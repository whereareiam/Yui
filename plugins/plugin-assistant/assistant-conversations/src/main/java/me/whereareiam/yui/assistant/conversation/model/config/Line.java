package me.whereareiam.yui.assistant.conversation.model.config;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One message of a conversation and what is expected of the answer. What is not named is not checked.
 */
@Getter
@Setter
public class Line {
	/**
	 * Who writes it.
	 */
	private @NotNull String by = "";

	/**
	 * What it says; {@code @Yui} in it mentions her.
	 */
	private @NotNull String says = "";

	/**
	 * Whether it is a Discord reply to Yui's last message.
	 */
	private boolean reply;

	/**
	 * Whether she posts an answer; {@code false} when she must stay silent.
	 */
	private @Nullable Boolean answers;

	/**
	 * The band she has its writer in afterwards.
	 */
	private @Nullable String band;

	/**
	 * Patterns the answer holds, upper and lower case alike.
	 */
	private @NotNull List<String> has = new ArrayList<>();

	/**
	 * Patterns the answer does not hold.
	 */
	private @NotNull List<String> lacks = new ArrayList<>();
}
