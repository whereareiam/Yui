package me.whereareiam.yui.common.authority;

import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.api.model.config.channels.DeclaredCategory;
import me.whereareiam.yui.api.model.config.channels.DeclaredChannel;
import me.whereareiam.yui.api.model.config.roles.DeclaredRole;
import me.whereareiam.yui.api.model.config.roles.Roles;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.atlas.FixedAtlasFiles;
import me.whereareiam.yui.common.atlas.file.AtlasIndex;
import me.whereareiam.yui.common.authority.file.ChannelsProvider;
import me.whereareiam.yui.common.authority.file.RolesProvider;
import me.whereareiam.yui.common.authority.layout.DeclaredKey;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Declared keys as Atlas names: what Yui keeps, what a declaration takes over before Yui keeps it, and nothing yet for
 * what Yui is still to make.
 */
class DeclaredNamesTest {
	private final StoredAuthority stored = new StoredAuthority();
	private final DeclaredNames names = new DeclaredNames(new FixedChannels(channels()), new FixedRoles(roles()), stored,
			new FixedAtlasFiles(new AtlasIndex(Map.of(
					"rules", new AtlasIndex.Entry("community.yml", Map.of("channel", Set.of(10L))),
					"main", new AtlasIndex.Entry("community.yml", Map.of("category", Set.of(20L))),
					"theme-team", new AtlasIndex.Entry("roles.yml", Map.of("role", Set.of(60L)))
			))));

	@Test
	void aTakenOverChannel_StandsForTheAtlasChannel_BeforeYuiKeepsIt() {
		assertEquals(Optional.of(Set.of(10L)), names.ids(DiscordKind.CHANNEL, "rules"));
		assertEquals(Optional.of(Set.of(20L)), names.ids(DiscordKind.CATEGORY, "main"));
	}

	@Test
	void aChannelTakenOverById_StandsForThatId() {
		assertEquals(Optional.of(Set.of(30L)), names.ids(DiscordKind.CHANNEL, "logs"));
	}

	@Test
	void aChannelYuiMakes_StandsForNoneYet() {
		assertEquals(Optional.of(Set.of()), names.ids(DiscordKind.CHANNEL, "new-room"));
	}

	@Test
	void aKeptChannel_StandsForTheChannelYuiKeeps() {
		stored.madeChannel(DeclaredKey.channel("rules").stored(), 11L);
		stored.madeChannel(DeclaredKey.channel("new-room").stored(), 12L);

		assertEquals(Optional.of(Set.of(11L)), names.ids(DiscordKind.CHANNEL, "rules"));
		assertEquals(Optional.of(Set.of(12L)), names.ids(DiscordKind.CHANNEL, "new-room"));
	}

	@Test
	void aDeclaredRole_StandsForWhatItTakesOver_ThenForTheRoleYuiKeeps() {
		assertEquals(Optional.of(Set.of(60L)), names.ids(DiscordKind.ROLE, "forgejo-theme"));
		assertEquals(Optional.of(Set.of()), names.ids(DiscordKind.ROLE, "anvil"));

		stored.madeRole("anvil", 50L);

		assertEquals(Optional.of(Set.of(50L)), names.ids(DiscordKind.ROLE, "anvil"));
		assertEquals(Optional.empty(), names.ids(DiscordKind.ROLE, "rules"));
	}

	@Test
	void anUndeclaredName_IsLeftToTheFiles() {
		assertEquals(Optional.empty(), names.ids(DiscordKind.CHANNEL, "audit"));
	}

	private static Channels channels() {
		DeclaredChannel rules = new DeclaredChannel();
		rules.setId("rules");
		DeclaredChannel logs = new DeclaredChannel();
		logs.setId("30");
		DeclaredCategory main = new DeclaredCategory();
		main.setId("main");
		main.setChannels(Map.of("rules", rules, "new-room", new DeclaredChannel()));

		Channels channels = new Channels();
		channels.setCategories(Map.of("main", main));
		channels.setChannels(Map.of("logs", logs));

		return channels;
	}

	private static Roles roles() {
		DeclaredRole theme = new DeclaredRole();
		theme.setId("theme-team");

		return new Roles(Map.of("forgejo-theme", theme, "anvil", new DeclaredRole()));
	}

	private static final class FixedRoles extends RolesProvider {
		private final @NotNull Roles roles;

		private FixedRoles(@NotNull Roles roles) {
			this.roles = roles;
		}

		@Override
		protected @NotNull Roles load() {
			return roles;
		}
	}

	private static final class FixedChannels extends ChannelsProvider {
		private final @NotNull Channels channels;

		private FixedChannels(@NotNull Channels channels) {
			this.channels = channels;
		}

		@Override
		protected @NotNull Channels load() {
			return channels;
		}
	}
}
