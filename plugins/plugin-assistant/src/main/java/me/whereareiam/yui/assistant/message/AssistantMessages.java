package me.whereareiam.yui.assistant.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/assistant.yml}: what an agent says around its answers: when it cannot answer, when a member
 * reached the day's limit, its staff buttons, and its call for help when a member's standing falls into its alert band.
 */
@Messages("assistant.assistant")
public interface AssistantMessages {
	@Default("I can't answer right now. Please try again in a little while.")
	@NotNull Message unavailable();

	@Default("You've asked me a lot today. Let's talk again tomorrow!")
	@NotNull Message spent();

	@Default("I'd rather not answer that one. Let's talk about something else?")
	@NotNull Message refused();

	@Default("Call staff")
	@NotNull Message callStaff();

	@Default("No, thanks")
	@NotNull Message noThanks();

	@Default("{role}, {member} needs a human: {summary}")
	@NotNull Message called(@NotNull String role, @NotNull String member, @NotNull String summary);

	@Default("{name}-san, {member} is being mean to me 🥺")
	@NotNull Message bullied(@NotNull String name, @NotNull String member);

	@Default("{roles}, {member} is being mean to me 🥺")
	@NotNull Message bulliedNobodyOnline(@NotNull String roles, @NotNull String member);
}
