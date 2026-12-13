package me.whereareiam.yui.rooms.type;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * What happens to a room when its owner leaves it and others stay: {@code keep}, {@code pass-on}, {@code close} or
 * {@code ask} in {@code rooms.yml}, where it is the server's default; an owner also picks {@link #PASS_TO}.
 */
public enum Departure {
	/**
	 * The room stays the owner's; they can come back to it.
	 */
	@JsonProperty("keep")
	KEEP,
	/**
	 * The room passes to whoever has been in it longest.
	 */
	@JsonProperty("pass-on")
	PASS_ON,
	/**
	 * The room passes to the member the owner named, or on as {@link #PASS_ON} when they are not in it.
	 */
	@JsonProperty("pass-to")
	PASS_TO,
	/**
	 * The room is closed for everyone.
	 */
	@JsonProperty("close")
	CLOSE,
	/**
	 * Yui asks the owner, in the room's chat; when they do not answer in time, the server's default happens, and the
	 * room passes on when that is to ask as well.
	 */
	@JsonProperty("ask")
	ASK
}
