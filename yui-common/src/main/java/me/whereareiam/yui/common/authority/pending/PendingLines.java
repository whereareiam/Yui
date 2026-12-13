package me.whereareiam.yui.common.authority.pending;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * How a waiting change reads in a list: in the confirmations channel, the review's preview and the audit trail.
 */
@Component
@RequiredArgsConstructor
public class PendingLines {
	private static final ChannelsMessages.Pending MESSAGES = new GeneratedChannelsMessages().pending();

	private final @NotNull TextService texts;

	/**
	 * @return the change as one line, in the given language
	 */
	public @NotNull String line(@NotNull Pending change, @NotNull DiscordLocale locale) {
		return switch (change) {
			case Pending.Deletion deletion -> texts.resolve(MESSAGES.deletion().line(deletion.getName()), locale);
			case Pending.RoleDeletion deletion -> texts.resolve(MESSAGES.roleDeletion().line(deletion.getName()), locale);
			case Pending.Take take -> texts.resolve(MESSAGES.take().line(take.getName(), take.getMembers().size()), locale);
		};
	}
}
