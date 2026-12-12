package me.whereareiam.yui.common.authority.layout;

import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.requests.restaction.order.OrderAction;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Keeps the order {@code channels/} gives: categories by their order, and Yui's channels within a category as they are
 * declared, in the places Yui's channels hold, so channels Yui does not keep stay where they are.
 */
@Component
class ChannelOrder {
	/**
	 * Puts the categories in the layout's order, and Yui's channels in its order within each category, in the places they
	 * hold.
	 */
	void apply(@NotNull Guild guild, @NotNull DeclaredLayout layout, @NotNull Map<DeclaredKey, Category> categories,
			   @NotNull Map<DeclaredKey, Long> ids) {
		List<GuildChannel> declaredCategories = new ArrayList<>(categories.values());
		sort(guild.modifyCategoryPositions(), declaredCategories);

		for (Map.Entry<DeclaredKey, Category> category : categories.entrySet()) {
			List<GuildChannel> inside = layout.channels().stream()
					.filter(item -> category.getKey().equals(item.getCategory()))
					.map(item -> guild.getGuildChannelById(ids.get(item.getKey())))
					.filter(Objects::nonNull)
					.toList();
			sort(category.getValue().modifyTextChannelPositions(), inside);
			sort(category.getValue().modifyVoiceChannelPositions(), inside);
		}
	}

	private static void sort(OrderAction<GuildChannel, ?> action, List<? extends GuildChannel> wanted) {
		List<GuildChannel> current = new ArrayList<>(action.getCurrentOrder());
		List<Integer> slots = new ArrayList<>();
		List<GuildChannel> ours = new ArrayList<>();
		for (GuildChannel channel : wanted) {
			int slot = current.indexOf(channel);
			if (slot < 0) continue;
			slots.add(slot);
			ours.add(channel);
		}
		slots.sort(Integer::compare);

		List<GuildChannel> target = new ArrayList<>(current);
		for (int index = 0; index < slots.size(); index++) target.set(slots.get(index), ours.get(index));
		if (target.equals(current)) return;

		for (int index = 0; index < target.size(); index++) action.selectPosition(target.get(index)).moveTo(index);
		action.complete();
	}
}
