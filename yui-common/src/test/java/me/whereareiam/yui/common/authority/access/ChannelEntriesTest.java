package me.whereareiam.yui.common.authority.access;

import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.AccessRequirements;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.channel.model.config.Channels;
import me.whereareiam.yui.api.channel.model.config.DeclaredCategory;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.common.authority.StoredAuthority;
import me.whereareiam.yui.common.authority.file.FixedChannels;
import me.whereareiam.yui.common.authority.layout.DeclaredKey;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Who sees a category: whom {@code channels/} declares, also before Authority keeps it, or else whom Discord's own
 * permissions let see it.
 */
class ChannelEntriesTest {
	private static final long CATEGORY = 10L;
	private static final AccessEntry DECLARED =
			new AccessEntry(AccessLevel.READ, AccessRequirements.of("role", List.of("verified")), null, null);

	private final StoredAuthority stored = new StoredAuthority();
	private final Channels channels = new Channels();
	private final Guild guild = mock(Guild.class);
	private final Category category = mock(Category.class);
	private final Role everyone = mock(Role.class);
	private final Role friends = mock(Role.class);
	private final ChannelEntries entries = new ChannelEntries(new FixedChannels(channels), stored, new FixedHomeGuild(guild));

	@BeforeEach
	void setUp() {
		when(everyone.isPublicRole()).thenReturn(true);
		when(friends.getId()).thenReturn("20");
		when(guild.getPublicRole()).thenReturn(everyone);
		when(guild.getRoles()).thenReturn(List.of(friends, everyone));
		when(guild.getGuildChannelById(CATEGORY)).thenReturn(category);
		when(category.getPermissionOverrides()).thenReturn(List.of());
	}

	@Test
	void aDeclaredCategory_IsSeenByWhomTheFilesSay() {
		declare(List.of(DECLARED));

		assertEquals(List.of(DECLARED), entries.of(CATEGORY));
	}

	@Test
	void aCategoryLeftToDiscord_IsSeenByEveryone_LessWhomAnOverwriteKeepsOut() {
		declare(List.of());
		sees(everyone);
		List<PermissionOverride> overrides = List.of(roleOverride(friends, Permission.VIEW_CHANNEL));
		when(category.getPermissionOverrides()).thenReturn(overrides);

		assertEquals(List.of(
				new AccessEntry(null, Requirements.none(), Set.of(Permission.VIEW_CHANNEL), null),
				new AccessEntry(null, AccessRequirements.of("role", List.of("20")), null, Set.of(Permission.VIEW_CHANNEL))
		), entries.of(CATEGORY));
	}

	@Test
	void aCategoryDiscordShutsToEveryone_IsSeenByTheRolesAndMembersItLetsIn() {
		sees(friends);
		PermissionOverride anna = mock(PermissionOverride.class);
		when(anna.getId()).thenReturn("7");
		when(anna.getAllowed()).thenReturn(EnumSet.of(Permission.VIEW_CHANNEL));
		when(anna.getDenied()).thenReturn(EnumSet.noneOf(Permission.class));
		when(category.getPermissionOverrides()).thenReturn(List.of(anna));

		assertEquals(List.of(
				new AccessEntry(null, AccessRequirements.of("role", List.of("20")), Set.of(Permission.VIEW_CHANNEL), null),
				new AccessEntry(null, AccessRequirements.of("user", List.of("7")), Set.of(Permission.VIEW_CHANNEL), null)
		), entries.of(CATEGORY));
	}

	@Test
	void aChannelTheServerDoesNotHave_IsSeenByNobody() {
		assertEquals(List.of(), entries.of(99L));
	}

	private void declare(List<AccessEntry> access) {
		DeclaredCategory rooms = new DeclaredCategory();
		rooms.setAccess(access);
		channels.setCategories(Map.of("rooms", rooms));
		stored.madeChannel(DeclaredKey.category("rooms").stored(), CATEGORY);
	}

	private void sees(Role role) {
		when(role.hasPermission(eq(category), anyCollection())).thenReturn(true);
	}

	private static PermissionOverride roleOverride(Role role, Permission denied) {
		PermissionOverride override = mock(PermissionOverride.class);
		String id = role.getId();
		when(override.isRoleOverride()).thenReturn(true);
		when(override.getRole()).thenReturn(role);
		when(override.getId()).thenReturn(id);
		when(override.getDenied()).thenReturn(EnumSet.of(denied));

		return override;
	}
}
