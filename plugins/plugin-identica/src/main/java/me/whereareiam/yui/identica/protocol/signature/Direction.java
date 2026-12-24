package me.whereareiam.yui.identica.protocol.signature;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * Which way signed bytes go, so that a request cannot be sent back as an answer.
 */
@Getter
@RequiredArgsConstructor
public enum Direction {
	REQUEST("request"),
	ANSWER("answer");

	/**
	 * How it is written in what is signed.
	 */
	private final @NotNull String wire;
}
