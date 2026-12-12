package me.whereareiam.yui.api.model.config.channels;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.type.authority.DeclaredChannelType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A channel of {@code channels.yml}: its type and who may see it. Its name and topic are texts.
 */
@Getter
@Setter
public class DeclaredChannel {
	/**
	 * What kind of channel it is: {@code text} unless it says otherwise. Discord cannot change a channel's type, so a
	 * new type makes a new channel and the old one waits to be deleted.
	 */
	private @NotNull DeclaredChannelType type = DeclaredChannelType.TEXT;

	/**
	 * Who may see it, in place of its category's; without it the channel is kept with its category's entries, and an
	 * empty list leaves its permissions to Discord: open to everyone the server lets see channels.
	 */
	private @Nullable List<AccessEntry> access;
}
