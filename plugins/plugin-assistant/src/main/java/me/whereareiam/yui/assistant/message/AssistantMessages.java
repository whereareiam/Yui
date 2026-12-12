package me.whereareiam.yui.assistant.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/assistant.yml}: what an agent says around its answers: when it cannot answer, when a member
 * reached the day's limit, and its staff buttons.
 */
@Messages("assistant.assistant")
public interface AssistantMessages {
	@Default("I can't answer right now. Please try again in a little while.")
	@NotNull Message unavailable();

	@Default("You've asked me a lot today. Let's talk again tomorrow!")
	@NotNull Message spent();

	@Default("Call staff")
	@NotNull Message callStaff();

	@Default("No, thanks")
	@NotNull Message noThanks();

	@Default("{role}, {member} needs a human: {summary}")
	@NotNull Message called(@NotNull String role, @NotNull String member, @NotNull String summary);

	@Default("Only the one who asked can press this.")
	@NotNull Message notYours();
}
