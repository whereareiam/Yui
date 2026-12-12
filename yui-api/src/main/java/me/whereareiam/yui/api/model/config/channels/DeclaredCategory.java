package me.whereareiam.yui.api.model.config.channels;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.authority.AccessEntry;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A category of {@code channels.yml}: who may see it, and its channels in the order they are shown. A channel without
 * access of its own is kept with the category's.
 */
@Getter
@Setter
public class DeclaredCategory {
	/**
	 * Who may see it; without entries Yui leaves its permissions to Discord.
	 */
	private @NotNull List<AccessEntry> access = List.of();

	/**
	 * Its channels by key.
	 */
	private @NotNull Map<String, DeclaredChannel> channels = new LinkedHashMap<>();
}
