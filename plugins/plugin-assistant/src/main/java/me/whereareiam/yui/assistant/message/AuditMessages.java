package me.whereareiam.yui.assistant.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/audit.yml}: Assistant's audit entry {@code assistant.standing}, a member's standing with an
 * agent falling into its alert band. {@code {agent}} is the agent, {@code {band}} the band, {@code {member}} the
 * member, {@code {points}} their points, {@code {channel}} where they wrote and {@code {link}} the message that tipped
 * it.
 */
@Messages("assistant.audit")
public interface AuditMessages {
	@NotNull Standing standing();

	/**
	 * The texts of {@code assistant.standing}.
	 */
	interface Standing {
		@Default("{agent}: a member fell to {band}")
		@NotNull Message title(@NotNull String agent, @NotNull String band);

		@Default("{member} is at {points} points after this message in {channel}: {link}")
		@NotNull Message description(@NotNull String member, long points, @NotNull String channel, @NotNull String link);
	}
}
