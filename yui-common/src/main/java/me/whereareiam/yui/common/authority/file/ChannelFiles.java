package me.whereareiam.yui.common.authority.file;

import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.api.model.config.channels.DeclaredCategory;
import me.whereareiam.yui.api.model.config.channels.DeclaredChannel;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The files of {@code channels/} put together: categories by their {@code order}, then by file and place in it, and
 * channels outside a category by file and place. A key that is no key, a category in two files, or a channel twice in
 * any files stops Yui, naming the files.
 */
final class ChannelFiles {
	private final List<Placed> categories = new ArrayList<>();
	private final Map<String, DeclaredChannel> channels = new LinkedHashMap<>();
	private final Map<String, String> categoryFiles = new HashMap<>();
	private final Map<String, String> channelFiles = new HashMap<>();

	/**
	 * Adds one file, read in the order of the files.
	 *
	 * @param file    the file, relative to {@code channels/}
	 * @param content what it declares
	 */
	void add(@NotNull String file, @NotNull Channels content) {
		for (Map.Entry<String, DeclaredCategory> category : content.getCategories().entrySet()) {
			String path = file + ": categories." + category.getKey();
			name(path, category.getKey());
			once(categoryFiles, category.getKey(), file, "category");
			categories.add(new Placed(category.getKey(), category.getValue(), categories.size()));
			category.getValue().getChannels().keySet().forEach(channel -> channel(file, path + ".channels." + channel, channel));
		}
		for (Map.Entry<String, DeclaredChannel> channel : content.getChannels().entrySet()) {
			channel(file, file + ": channels." + channel.getKey(), channel.getKey());
			channels.put(channel.getKey(), channel.getValue());
		}
	}

	/**
	 * @return every file's categories and channels in one layout
	 */
	@NotNull Channels merged() {
		Map<String, DeclaredCategory> ordered = new LinkedHashMap<>();
		categories.stream()
				.sorted(Comparator.comparingInt((Placed placed) -> placed.category().getOrder()).thenComparingInt(Placed::place))
				.forEach(placed -> ordered.put(placed.key(), placed.category()));

		Channels merged = new Channels();
		merged.setCategories(ordered);
		merged.setChannels(new LinkedHashMap<>(channels));

		return merged;
	}

	private void channel(String file, String path, String key) {
		name(path, key);
		once(channelFiles, key, file, "channel");
	}

	private static void once(Map<String, String> seen, String key, String file, String what) {
		String before = seen.putIfAbsent(key, file);
		if (before != null)
			throw new IllegalStateException("channels/: the " + what + " " + key + " is declared in " + before + " and " + file
					+ "; a " + what + "'s key is unique");
	}

	private static void name(String path, String key) {
		if (!StyleColor.NAME.matcher(key).matches())
			throw new IllegalStateException("channels/" + path + " is no key; write lower case letters, digits and -");
	}

	/**
	 * A category and where it stands among the files.
	 */
	private record Placed(String key, DeclaredCategory category, int place) {
	}
}
