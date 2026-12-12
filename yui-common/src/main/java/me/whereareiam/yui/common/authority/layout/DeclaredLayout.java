package me.whereareiam.yui.common.authority.layout;

import lombok.Value;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.api.model.config.channels.DeclaredCategory;
import me.whereareiam.yui.api.model.config.channels.DeclaredChannel;
import me.whereareiam.yui.api.type.authority.DeclaredChannelType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The files of {@code channels/} as Yui keeps them: every category, then every channel, in the file's order, each with the access it
 * is kept with.
 */
@Value
public class DeclaredLayout {
	/**
	 * The categories and channels.
	 */
	@NotNull List<Item> items;

	public static @NotNull DeclaredLayout of(@NotNull Channels channels) {
		List<Item> categories = new ArrayList<>();
		List<Item> inside = new ArrayList<>();

		for (Map.Entry<String, DeclaredCategory> entry : channels.getCategories().entrySet()) {
			DeclaredKey category = DeclaredKey.category(entry.getKey());
			String path = "channels.categories." + entry.getKey();
			List<AccessEntry> access = kept(entry.getValue().getAccess());
			categories.add(new Item(category, null, null, access, path + ".access", entry.getValue().getId()));

			for (Map.Entry<String, DeclaredChannel> channel : entry.getValue().getChannels().entrySet())
				inside.add(channel(channel, category, access, path));
		}
		for (Map.Entry<String, DeclaredChannel> channel : channels.getChannels().entrySet())
			inside.add(channel(channel, null, null, "channels"));

		List<Item> items = new ArrayList<>(categories);
		items.addAll(inside);

		return new DeclaredLayout(List.copyOf(items));
	}

	/**
	 * @return the keys of every category and channel
	 */
	public @NotNull Set<DeclaredKey> keys() {
		return items.stream().map(Item::getKey).collect(Collectors.toSet());
	}

	/**
	 * @return the categories, in order
	 */
	public @NotNull List<Item> categories() {
		return items.stream().filter(Item::isCategory).toList();
	}

	/**
	 * @return the channels, in order
	 */
	public @NotNull List<Item> channels() {
		return items.stream().filter(item -> !item.isCategory()).toList();
	}

	// A channel without access of its own is kept with its category's, at the category's path.
	private static Item channel(Map.Entry<String, DeclaredChannel> entry, @Nullable DeclaredKey category,
								@Nullable List<AccessEntry> categoryAccess, String parentPath) {
		DeclaredChannel channel = entry.getValue();
		String own = parentPath + ".channels." + entry.getKey() + ".access";
		if (channel.getAccess() != null)
			return new Item(DeclaredKey.channel(entry.getKey()), channel.getType(), category, kept(channel.getAccess()), own,
					channel.getId());

		String inherited = category == null ? own : parentPath + ".access";

		return new Item(DeclaredKey.channel(entry.getKey()), channel.getType(), category, categoryAccess, inherited, channel.getId());
	}

	// No entries leave the permissions to Discord: nothing is kept.
	private static @Nullable List<AccessEntry> kept(List<AccessEntry> access) {
		return access.isEmpty() ? null : List.copyOf(access);
	}

	/**
	 * A category or channel of the file.
	 */
	@Value
	public static class Item {
		/**
		 * Its key.
		 */
		@NotNull DeclaredKey key;

		/**
		 * A channel's type; {@code null} for a category.
		 */
		@Nullable DeclaredChannelType type;

		/**
		 * The category a channel is in; {@code null} for a category and a channel outside any.
		 */
		@Nullable DeclaredKey category;

		/**
		 * The entries it is kept with; {@code null} when Yui leaves its permissions to Discord.
		 */
		@Nullable List<AccessEntry> access;

		/**
		 * Where its entries stand in the file.
		 */
		@NotNull String accessPath;

		/**
		 * The existing category or channel it takes over, an Atlas name or an id; {@code null} to make one.
		 */
		@Nullable String takeOver;

		/**
		 * @return whether it is a category
		 */
		public boolean isCategory() {
			return type == null;
		}
	}
}
