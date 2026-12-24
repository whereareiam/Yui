package me.whereareiam.yui.identica.protocol.exchange.exception;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/**
 * A signed request says nothing Yui can take; it is answered with its status.
 */
@Getter
public class MalformedExchangeException extends RuntimeException {
	private static final int MALFORMED = 400;
	private static final int OTHER_VERSION = 426;

	private final int status;

	private MalformedExchangeException(int status, @NotNull String problem) {
		super(problem);
		this.status = status;
	}

	/**
	 * @param problem what is wrong, without repeating the body
	 * @return the exception for a body that is not readable
	 */
	public static @NotNull MalformedExchangeException because(@NotNull String problem) {
		return new MalformedExchangeException(MALFORMED, problem);
	}

	/**
	 * @param version the version the body names
	 * @return the exception for a version Yui does not speak
	 */
	public static @NotNull MalformedExchangeException version(int version) {
		return new MalformedExchangeException(OTHER_VERSION, "It speaks version " + version + " of the protocol");
	}
}
