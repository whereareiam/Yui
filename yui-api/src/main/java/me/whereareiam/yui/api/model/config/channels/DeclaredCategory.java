package me.whereareiam.yui.api.model.config.channels;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.authority.AccessEntry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A category of {@code channels/}: where it is shown, an existing category Yui takes over, who may see it, and its
 * channels in the order they are shown. A channel without access of its own is kept with the category's.
 */
@Getter
@Setter
public class DeclaredCategory {
	/**
	 * Where it is shown among the categories, smallest first; categories of one order follow their files.
	 */
	private int order;

	/**
	 * An existing category Yui takes over instead of making one: an Atlas name or an id. Taking over replaces its role
	 * overwrites with its access. Read only until Yui keeps the category.
	 */
	private @Nullable String id;

	/**
	 * Who may see it; without entries Yui leaves its permissions to Discord.
	 */
	private @NotNull List<AccessEntry> access = List.of();

	/**
	 * Its channels by key.
	 */
	private @NotNull Map<String, DeclaredChannel> channels = new LinkedHashMap<>();
}
