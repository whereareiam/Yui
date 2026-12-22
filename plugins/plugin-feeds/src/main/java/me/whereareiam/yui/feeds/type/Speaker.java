package me.whereareiam.yui.feeds.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

/**
 * Whom a route's posts show as their author.
 */
@Getter
@RequiredArgsConstructor
public enum Speaker {
	/**
	 * Yui itself.
	 */
	YUI("yui"),
	/**
	 * The service the event comes from, by its name and logo, such as GitHub. Yui posts through a webhook of its own in
	 * the channel, which it makes the first time, so it needs the permission to manage the channel's webhooks.
	 */
	SERVICE("service");

	/**
	 * How {@code as} names it.
	 */
	private final @NotNull String key;

	/**
	 * @param key how {@code as} names it, in any case
	 * @return the speaker
	 * @throws IllegalArgumentException when none has that name
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull Speaker of(@NotNull String key) {
		return Arrays.stream(values())
				.filter(speaker -> speaker.key.equalsIgnoreCase(key))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Feeds can post as yui or as service, not as " + key));
	}
}
