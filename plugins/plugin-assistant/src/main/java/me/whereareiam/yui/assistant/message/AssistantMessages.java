package me.whereareiam.yui.assistant.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/assistant.yml}: what an agent says when it cannot answer.
 */
@Messages("assistant.assistant")
public interface AssistantMessages {
	@Default("I can't answer right now. Please try again in a little while.")
	@NotNull Message unavailable();
}
