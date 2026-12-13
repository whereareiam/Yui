package me.whereareiam.yui.rooms.model;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * What Rooms keeps of a room besides its conversation, so it survives a restart: its setup, whether it is locked and the
 * members kicked from it. Its owner and invited members are the people of its conversation, kept by Conversations.
 */
@Value
@Builder(toBuilder = true)
public class KeptRoom {
	/**
	 * The room's voice channel, by id.
	 */
	long channel;

	@NotNull Setup setup;

	/**
	 * The members kicked, kept out while the room lives, by user id.
	 */
	@Singular("barred")
	@NotNull Set<Long> barred;

	boolean locked;
}
