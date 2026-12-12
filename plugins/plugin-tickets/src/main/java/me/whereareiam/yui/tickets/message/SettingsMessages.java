package me.whereareiam.yui.tickets.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/settings.yml}: the texts that go with {@code settings.yml}, such as a ticket thread's name.
 */
@Messages("tickets.settings")
public interface SettingsMessages {
	@Default("{topic} · {opener}")
	@NotNull Message threadName(@NotNull String topic, @NotNull String opener);
}
