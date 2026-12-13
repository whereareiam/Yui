package me.whereareiam.yui.feeds.condition;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The settings of a condition that lists names, any of which matches: {@code feeds:sender: [whereareiam, renovate]}.
 */
@Getter
public final class NamePatterns {
	private final @NotNull List<NamePattern> names;

	@JsonCreator
	private NamePatterns(@JsonProperty("names") @NotNull List<NamePattern> names) {
		this.names = List.copyOf(names);
	}

	/**
	 * @param name a name, or null for an event without one
	 * @return whether one of the names matches it
	 */
	public boolean match(@Nullable String name) {
		return names.stream().anyMatch(pattern -> pattern.matches(name));
	}
}
