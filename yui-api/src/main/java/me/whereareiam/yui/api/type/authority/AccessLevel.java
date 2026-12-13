package me.whereareiam.yui.api.type.authority;

import lombok.Getter;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * What an {@link AccessEntry} lets its members do in a channel, written in lower case ({@code level: write}). Each level
 * builds on the one before it: {@code write} on {@code read}, {@code voice} on {@code write}, {@code moderate} on
 * {@code voice}.
 */
public enum AccessLevel {
	/**
	 * See the channel and read its history.
	 */
	READ(EnumSet.of(Permission.VIEW_CHANNEL, Permission.MESSAGE_HISTORY)),

	/**
	 * Read, and write as a chat is written in today: send, react, attach files, embed links, use external emoji and
	 * stickers, send voice messages, create polls, use application commands and apps, start and write in threads.
	 */
	WRITE(with(READ,
			Permission.MESSAGE_SEND, Permission.MESSAGE_ADD_REACTION, Permission.MESSAGE_ATTACH_FILES,
			Permission.MESSAGE_EMBED_LINKS, Permission.MESSAGE_EXT_EMOJI, Permission.MESSAGE_EXT_STICKER,
			Permission.MESSAGE_ATTACH_VOICE_MESSAGE, Permission.MESSAGE_SEND_POLLS,
			Permission.USE_APPLICATION_COMMANDS, Permission.USE_EXTERNAL_APPLICATIONS,
			Permission.CREATE_PUBLIC_THREADS, Permission.MESSAGE_SEND_IN_THREADS
	)),

	/**
	 * Write, and join a voice or stage channel: connect, speak, stream, use voice activity.
	 */
	VOICE(with(WRITE, Permission.VOICE_CONNECT, Permission.VOICE_SPEAK, Permission.VOICE_STREAM, Permission.VOICE_USE_VAD)),

	/**
	 * Write and join, and keep order: manage messages and threads, mute, deafen and move members.
	 */
	MODERATE(with(VOICE,
			Permission.MESSAGE_MANAGE, Permission.MANAGE_THREADS,
			Permission.VOICE_MUTE_OTHERS, Permission.VOICE_DEAF_OTHERS, Permission.VOICE_MOVE_OTHERS
	));

	/**
	 * The permissions the level allows.
	 */
	@Getter
	private final @NotNull Set<Permission> permissions;

	AccessLevel(@NotNull EnumSet<Permission> permissions) {
		this.permissions = Collections.unmodifiableSet(permissions);
	}

	// The permissions of a level below, and more.
	private static EnumSet<Permission> with(AccessLevel below, Permission... more) {
		EnumSet<Permission> permissions = EnumSet.copyOf(below.permissions);
		permissions.addAll(Set.of(more));

		return permissions;
	}
}
