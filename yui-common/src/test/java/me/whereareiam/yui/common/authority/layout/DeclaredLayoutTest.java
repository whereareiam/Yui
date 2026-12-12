package me.whereareiam.yui.common.authority.layout;

import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.api.model.config.channels.DeclaredCategory;
import me.whereareiam.yui.api.model.config.channels.DeclaredChannel;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.api.type.authority.DeclaredChannelType;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@code channels.yml} as Yui keeps it: categories before channels in the file's order, and the access each is kept with.
 */
class DeclaredLayoutTest {
	private static final AccessEntry READ = new AccessEntry(AccessLevel.READ, Requirements.none(), null, null);
	private static final AccessEntry WRITE = new AccessEntry(AccessLevel.WRITE, Requirements.none(), null, null);

	@Test
	void categoriesComeFirst_ThenChannelsInTheFilesOrder() {
		DeclaredLayout layout = DeclaredLayout.of(channels());

		assertEquals(List.of(DeclaredKey.category("socialismus"), DeclaredKey.category("open")),
				layout.categories().stream().map(DeclaredLayout.Item::getKey).toList());
		assertEquals(List.of(DeclaredKey.channel("s-help-ru"), DeclaredKey.channel("s-news"), DeclaredKey.channel("s-public"),
						DeclaredKey.channel("lobby"), DeclaredKey.channel("rules")),
				layout.channels().stream().map(DeclaredLayout.Item::getKey).toList());
	}

	@Test
	void aChannelWithoutAccess_IsKeptWithItsCategorys() {
		DeclaredLayout.Item news = item(DeclaredLayout.of(channels()), "s-news");

		assertEquals(List.of(READ), news.getAccess());
		assertEquals("channels.categories.socialismus.access", news.getAccessPath());
		assertEquals(DeclaredKey.category("socialismus"), news.getCategory());
		assertEquals(DeclaredChannelType.ANNOUNCEMENT, news.getType());
	}

	@Test
	void aChannelWithAccess_IsKeptWithItsOwn() {
		DeclaredLayout.Item help = item(DeclaredLayout.of(channels()), "s-help-ru");

		assertEquals(List.of(WRITE), help.getAccess());
		assertEquals("channels.categories.socialismus.channels.s-help-ru.access", help.getAccessPath());
	}

	@Test
	void emptyAccess_LeavesThePermissionsToDiscord() {
		DeclaredLayout layout = DeclaredLayout.of(channels());

		assertNull(item(layout, "s-public").getAccess());
		assertNull(item(layout, "lobby").getAccess());
		assertNull(item(layout, "rules").getAccess());
		assertNull(layout.categories().get(1).getAccess());
	}

	private static DeclaredLayout.Item item(DeclaredLayout layout, String channel) {
		return layout.channels().stream().filter(item -> item.getKey().equals(DeclaredKey.channel(channel))).findFirst().orElseThrow();
	}

	private static Channels channels() {
		DeclaredCategory socialismus = new DeclaredCategory();
		socialismus.setAccess(List.of(READ));
		Map<String, DeclaredChannel> inside = new LinkedHashMap<>();
		inside.put("s-help-ru", channel(DeclaredChannelType.TEXT, List.of(WRITE)));
		inside.put("s-news", channel(DeclaredChannelType.ANNOUNCEMENT, null));
		inside.put("s-public", channel(DeclaredChannelType.TEXT, List.of()));
		socialismus.setChannels(inside);

		DeclaredCategory open = new DeclaredCategory();
		open.setChannels(new LinkedHashMap<>(Map.of("lobby", channel(DeclaredChannelType.VOICE, null))));

		Map<String, DeclaredCategory> categories = new LinkedHashMap<>();
		categories.put("socialismus", socialismus);
		categories.put("open", open);

		Channels channels = new Channels();
		channels.setCategories(categories);
		channels.setChannels(new LinkedHashMap<>(Map.of("rules", channel(DeclaredChannelType.TEXT, null))));
		return channels;
	}

	private static DeclaredChannel channel(DeclaredChannelType type, List<AccessEntry> access) {
		DeclaredChannel channel = new DeclaredChannel();
		channel.setType(type);
		channel.setAccess(access);
		return channel;
	}
}
