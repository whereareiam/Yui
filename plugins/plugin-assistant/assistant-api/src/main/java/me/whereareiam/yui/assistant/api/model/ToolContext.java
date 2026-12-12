package me.whereareiam.yui.assistant.api.model;

import lombok.Value;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;

/**
 * The message an agent answers when it calls a tool.
 */
@Value
public class ToolContext {
	/**
	 * The agent's name in {@code agents.yml}.
	 */
	@NotNull String agent;

	/**
	 * The message, with its channel and author.
	 */
	@NotNull Message message;

	/**
	 * Its author as a member of the server.
	 */
	@NotNull Member member;
}
