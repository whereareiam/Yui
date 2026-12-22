package me.whereareiam.yui.feeds.type;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

/**
 * How a route posts the events it takes.
 */
@Getter
@RequiredArgsConstructor
public enum PostLook {
	/**
	 * An embed: what happened, the subject's first words and who did it. Every kind of event can be posted so.
	 */
	EMBED("embed"),
	/**
	 * A release as an announcement: the release notes' heading and first paragraph as a message, with buttons to the
	 * download, the changes since the previous release and the release itself. Only releases can be posted so.
	 */
	ANNOUNCEMENT("announcement");

	/**
	 * How {@code look} names it.
	 */
	private final @NotNull String key;

	/**
	 * @param key how {@code look} names it, in any case
	 * @return the look
	 * @throws IllegalArgumentException when no look has that name
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull PostLook of(@NotNull String key) {
		return Arrays.stream(values())
				.filter(look -> look.key.equalsIgnoreCase(key))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("Feeds knows no look " + key + "; it knows embed and announcement"));
	}
}
