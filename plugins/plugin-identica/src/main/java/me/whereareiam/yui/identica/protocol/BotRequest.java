package me.whereareiam.yui.identica.protocol;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ValueNode;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One thing Yui asks of a network, with what the action needs to know.
 *
 * <pre>{@code
 * BotRequest.of(BotAction.NOTICES_SET, member).with("account", account).with("on", true)
 * }</pre>
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class BotRequest {
	private final @NotNull BotAction action;
	private final @NotNull Map<String, ValueNode> fields;

	/**
	 * @param action what is asked
	 * @return the request, about no member
	 */
	public static @NotNull BotRequest of(@NotNull BotAction action) {
		return new BotRequest(action, Map.of());
	}

	/**
	 * @param action what is asked
	 * @param user   the member who asks, by id; the network decides what they may do
	 * @return the request
	 */
	public static @NotNull BotRequest of(@NotNull BotAction action, long user) {
		return of(action).with("user", Long.toString(user));
	}

	/**
	 * @param field a field's name
	 * @param value its text
	 * @return this request with the field after those it has
	 */
	public @NotNull BotRequest with(@NotNull String field, @NotNull String value) {
		return with(field, JsonNodeFactory.instance.textNode(value));
	}

	/**
	 * @param field a field's name
	 * @param value its number
	 * @return this request with the field after those it has
	 */
	public @NotNull BotRequest with(@NotNull String field, int value) {
		return with(field, JsonNodeFactory.instance.numberNode(value));
	}

	/**
	 * @param field a field's name
	 * @param value whether it is so
	 * @return this request with the field after those it has
	 */
	public @NotNull BotRequest with(@NotNull String field, boolean value) {
		return with(field, JsonNodeFactory.instance.booleanNode(value));
	}

	private BotRequest with(String field, ValueNode value) {
		Map<String, ValueNode> more = new LinkedHashMap<>(fields);
		more.put(field, value);

		return new BotRequest(action, more);
	}

	// Its fields hold codes, so they stay out of whatever writes a request down.
	@Override
	public @NotNull String toString() {
		return action.getWire();
	}
}
