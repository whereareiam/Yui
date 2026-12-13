package me.whereareiam.yui.api.web;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A webhook as an outside service sent it: its headers and its body, unread, so that a receiver can check a signature
 * over the exact bytes before it reads them.
 */
public final class WebhookRequest {
	private final @NotNull Map<String, List<String>> headers;
	@Getter
	private final byte @NotNull [] body;

	/**
	 * @param headers the request's headers, by name in any case
	 * @param body    the request's body
	 */
	public WebhookRequest(@NotNull Map<String, List<String>> headers, byte @NotNull [] body) {
		Map<String, List<String>> named = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		headers.forEach((name, values) -> named.put(name, List.copyOf(values)));

		this.headers = named;
		this.body = body.clone();
	}

	/**
	 * @param name a header's name, in any case
	 * @return the header's first value, when the request has it
	 */
	public @NotNull Optional<String> header(@NotNull String name) {
		return Optional.ofNullable(headers.get(name)).filter(values -> !values.isEmpty()).map(List::getFirst);
	}
}
