package me.whereareiam.yui.adapter.web;

import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

/**
 * The method of a request, as far as Yui tells them apart: a webhook is a {@link #POST}, and every other is refused.
 */
enum RequestMethod {
	POST,
	/**
	 * Any other.
	 */
	OTHER;

	/**
	 * @param method the method as the request names it
	 * @return the one it names, {@link #OTHER} for any other
	 */
	static @NotNull RequestMethod of(@NotNull String method) {
		return Arrays.stream(values()).filter(value -> value != OTHER && value.name().equals(method)).findFirst().orElse(OTHER);
	}
}
