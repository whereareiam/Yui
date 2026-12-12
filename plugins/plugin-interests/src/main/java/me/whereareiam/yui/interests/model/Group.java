package me.whereareiam.yui.interests.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.config.ConfigId;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * One file of {@code groups/}: a question members are asked when its {@code requires} holds for them, with the items
 * they may pick. Yui reads it through the constructor marked {@code @JsonCreator}; the constructor without parameters
 * holds the defaults.
 *
 * <pre>{@code
 * # groups/software.yml
 * order: 20
 * requires:
 *   - interests:picked: [development, administration]
 * min: 0
 * max: 4
 * items:
 *   yui:
 *     role: "123456789012345678"
 *     link: https://github.com/whereareiam/Yui
 * }</pre>
 */
@Getter
public class Group {
	/**
	 * Where the group is asked among the others, lowest first; groups of the same order follow their files' names.
	 */
	private final int order;

	/**
	 * Who is asked the group; a member for whom it stops holding keeps their picks of it, which count as not picked
	 * until it holds again. Without one, everyone is asked.
	 */
	private final @NotNull Requirements requires;

	/**
	 * How many items a member must pick before going on.
	 */
	private final int min;

	/**
	 * How many items a member may pick at most; without one, all of them.
	 */
	private final @Nullable Integer max;

	/**
	 * The items, by id, in the order they are offered; each id is checked as the file is read.
	 */
	private final @NotNull Map<String, Item> items;

	public Group() {
		this(0, Requirements.none(), 0, null, Map.of());
	}

	@JsonCreator
	public Group(
			@JsonProperty("order") int order,
			@JsonProperty("requires") @Nullable Requirements requires,
			@JsonProperty("min") int min,
			@JsonProperty("max") @Nullable Integer max,
			@JsonProperty("items") @Nullable Map<ConfigId, Item> items
	) {
		this.order = order;
		this.requires = Objects.requireNonNullElseGet(requires, Requirements::none);
		this.min = min;
		this.max = max;
		this.items = Collections.unmodifiableMap(new LinkedHashMap<>(byName(Objects.requireNonNullElse(items, Map.of()))));
	}

	/**
	 * @return how many items a member may pick at most
	 */
	public int most() {
		return max == null ? items.size() : Math.min(max, items.size());
	}

	// The items by their ids as text, in the file's order.
	private static Map<String, Item> byName(Map<ConfigId, Item> items) {
		Map<String, Item> named = new LinkedHashMap<>();
		items.forEach((id, item) -> named.put(id.toString(), item));

		return named;
	}
}
