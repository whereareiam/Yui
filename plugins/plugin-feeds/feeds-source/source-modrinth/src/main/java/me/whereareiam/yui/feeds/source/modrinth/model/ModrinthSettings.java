package me.whereareiam.yui.feeds.source.modrinth.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@code plugins/feeds-modrinth/settings.yml}: the projects to watch, by slug or id, and how often to look.
 *
 * <pre>{@code
 * projects: [sodium, iris]
 * every: 30m
 * }</pre>
 */
@Getter
public class ModrinthSettings {
	private final @NotNull List<String> projects;
	private final @NotNull Duration every;

	public ModrinthSettings() {
		this(null, null);
	}

	@JsonCreator
	public ModrinthSettings(@JsonProperty("projects") @Nullable List<String> projects, @JsonProperty("every") @Nullable Duration every) {
		this.projects = projects == null ? List.of() : List.copyOf(projects);
		this.every = every == null ? Duration.ofMinutes(30) : every;
	}
}
