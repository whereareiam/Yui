package me.whereareiam.yui.api.type.authority;

import lombok.Getter;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * What an {@link AccessEntry} lets its members do in a channel, written in lower case ({@code level: write}). Each level
 * includes the one before it where they share permissions.
 */
public enum AccessLevel {
	/**
	 * See the channel and read its history.
	 */
	READ(EnumSet.of(Permission.VIEW_CHANNEL, Permission.MESSAGE_HISTORY)),

	/**
	 * Read, and write: send, react, attach, embed, use external emoji, start and write in threads.
	 */
	WRITE(EnumSet.of(
			Permission.VIEW_CHANNEL, Permission.MESSAGE_HISTORY,
			Permission.MESSAGE_SEND, Permission.MESSAGE_ADD_REACTION, Permission.MESSAGE_ATTACH_FILES,
			Permission.MESSAGE_EMBED_LINKS, Permission.MESSAGE_EXT_EMOJI,
			Permission.CREATE_PUBLIC_THREADS, Permission.MESSAGE_SEND_IN_THREADS
	)),

	/**
	 * Join a voice or stage channel: connect, speak, stream, use voice activity, and write in its chat.
	 */
	VOICE(EnumSet.of(
			Permission.VIEW_CHANNEL, Permission.MESSAGE_HISTORY, Permission.MESSAGE_SEND,
			Permission.VOICE_CONNECT, Permission.VOICE_SPEAK, Permission.VOICE_STREAM, Permission.VOICE_USE_VAD
	)),

	/**
	 * Write and join, and keep order: manage messages and threads, mute, deafen and move members.
	 */
	MODERATE(EnumSet.of(
			Permission.VIEW_CHANNEL, Permission.MESSAGE_HISTORY,
			Permission.MESSAGE_SEND, Permission.MESSAGE_ADD_REACTION, Permission.MESSAGE_ATTACH_FILES,
			Permission.MESSAGE_EMBED_LINKS, Permission.MESSAGE_EXT_EMOJI,
			Permission.CREATE_PUBLIC_THREADS, Permission.MESSAGE_SEND_IN_THREADS,
			Permission.VOICE_CONNECT, Permission.VOICE_SPEAK, Permission.VOICE_STREAM, Permission.VOICE_USE_VAD,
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
}
