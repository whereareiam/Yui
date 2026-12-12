package me.whereareiam.yui.assistant.model.config.agent.knowledge;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code knowledge} of an agent: the sources its sandbox is filled from, the files of it put into its instructions
 * whole, and how often it is filled anew; without {@code refresh}, only by {@code /assistant sync}.
 */
@Getter
@Setter
public class KnowledgeEntry {
	private @NotNull List<SourceEntry> sources = new ArrayList<>();

	@JsonProperty("prompt-files")
	private @NotNull List<String> promptFiles = new ArrayList<>();

	private @Nullable Duration refresh;
}
