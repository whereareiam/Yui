package me.whereareiam.yui.identica.connection.exception;

import org.jetbrains.annotations.NotNull;

/**
 * A request is not from a network Yui knows; its sender is told nothing but that, and the reason is for Yui's log.
 */
public class UntrustedRequestException extends RuntimeException {
	public UntrustedRequestException(@NotNull String reason) {
		super(reason);
	}
}
