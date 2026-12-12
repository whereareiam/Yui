package me.whereareiam.yui.adapter.command.message.server;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import org.jetbrains.annotations.NotNull;

/**
 * {@code commands.authority}: {@code /yui authority pending}, which reviews the changes to channels that wait.
 */
public interface AuthorityMessages {
	@Default("Review the changes to channels that wait for confirmation")
	@NotNull Message description();

	@Default("/yui authority pending")
	@NotNull Message example();
}
