package me.whereareiam.yui.api.permission;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.interactions.Interaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Where someone acts at a place where requirements are checked: in a server or a direct message, and in which channel,
 * the same whether they used a command or a button or wrote a message. Conditions about where, such as
 * {@code channels:}, take it.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class Location {
	private final boolean server;
	private final @Nullable Channel channel;

	/**
	 * @param interaction a command, button or menu
	 * @return where it was used
	 */
	public static @NotNull Location of(@NotNull Interaction interaction) {
		return new Location(interaction.isFromGuild(), interaction.getChannel());
	}

	/**
	 * @param message a message
	 * @return where it was written
	 */
	public static @NotNull Location of(@NotNull Message message) {
		return new Location(message.isFromGuild(), message.getChannel());
	}

	/**
	 * @return whether it is in a server, not a direct message
	 */
	public boolean inServer() {
		return server;
	}

	/**
	 * @return the channel, empty when Discord did not say, as for an interaction in a channel Yui cannot see
	 */
	public @NotNull Optional<Channel> channel() {
		return Optional.ofNullable(channel);
	}
}
