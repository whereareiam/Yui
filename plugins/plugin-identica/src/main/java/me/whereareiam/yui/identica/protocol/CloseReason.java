package me.whereareiam.yui.identica.protocol;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Why a question whether a login is the member's needs no answer from Discord any more.
 */
public enum CloseReason {
	/**
	 * It was answered in the game.
	 */
	ANSWERED,
	/**
	 * The login no longer waits, for whatever reason.
	 */
	ENDED;

	/**
	 * @param name the reason as the network writes it
	 * @return the reason; {@link #ENDED} for every one but an answer
	 */
	@JsonCreator
	public static @NotNull CloseReason of(@Nullable String name) {
		return ANSWERED.name().equals(name) ? ANSWERED : ENDED;
	}
}
