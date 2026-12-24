package me.whereareiam.yui.common.authority.role;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.NoTexts;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.role.model.config.DeclaredRole;
import me.whereareiam.yui.api.role.model.config.Roles;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.common.atlas.AtlasKinds;
import me.whereareiam.yui.common.atlas.DefaultAtlas;
import me.whereareiam.yui.common.atlas.FixedAtlasFiles;
import me.whereareiam.yui.common.atlas.file.AtlasIndex;
import me.whereareiam.yui.common.authority.StoredAuthority;
import me.whereareiam.yui.common.authority.layout.AuthorityAudit;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.managers.RoleManager;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import net.dv8tion.jda.api.requests.restaction.RoleAction;
import net.dv8tion.jda.api.requests.restaction.order.RoleOrderAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Bringing Discord's roles in line with {@code roles/}: a missing role is made, an existing one taken over, a kept one
 * kept as declared, one that left the files waits to be deleted, and none is touched at or above Yui's own role.
 */
class RoleLayoutTest {
	private final StoredAuthority stored = new StoredAuthority();
	private final RecordingAuditService audit = new RecordingAuditService();
	private final Guild guild = mock(Guild.class);
	private final SelfMember self = mock(SelfMember.class);
	private final List<Role> order = new ArrayList<>();
	private RoleLayout layout;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		when(guild.getSelfMember()).thenReturn(self);
		when(self.hasPermission(anyCollection())).thenReturn(true);
		RoleOrderAction positions = mock(RoleOrderAction.class);
		when(positions.getCurrentOrder()).thenReturn(order);
		when(guild.modifyRolePositions(false)).thenReturn(positions);

		Settings settings = new Settings();
		settings.setLocale(DiscordLocale.ENGLISH_US);
		ObjectProvider<Settings> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(settings);
		DefaultAtlas atlas = new DefaultAtlas(new FixedAtlasFiles(new AtlasIndex(Map.of(
				"forgejo", new AtlasIndex.Entry("roles.yml", Map.of("role", Set.of(60L)))
		))), new AtlasKinds(), List.of());
		AuthorityAudit authorityAudit = new AuthorityAudit(new KeyTextService(), audit, new PlainEmbeds());

		layout = new RoleLayout(new FixedHomeGuild(guild), provider, stored, new NoTexts(), authorityAudit,
				new RoleTakeOver(atlas, stored, authorityAudit));
	}

	@Test
	void aMissingRole_IsMadeAsDeclaredAndRemembered() {
		Role anvil = role(50L, "anvil", true);
		RoleAction make = mock(RoleAction.class, RETURNS_SELF);
		when(make.complete()).thenReturn(anvil);
		when(guild.createRole()).thenReturn(make);

		Map<String, Long> ids = layout.apply(roles(Map.of("anvil", anvil())));

		assertEquals(Map.of("anvil", 50L), ids);
		assertEquals(Map.of("anvil", 50L), stored.madeRoles());
		verify(make).setName("anvil");
		verify(make).setColor(0xE67E22);
		verify(make).setMentionable(true);
		verify(make).setPermissions(EnumSet.noneOf(Permission.class));
		assertEquals(1, audit.recorded().size());
	}

	@Test
	void anExistingRole_IsTakenOverByItsAtlasName() {
		Role forgejo = role(60L, "forgejo-theme", true);
		when(guild.getRoleById(60L)).thenReturn(forgejo);
		DeclaredRole declared = new DeclaredRole();
		declared.setId("forgejo");

		layout.apply(roles(Map.of("forgejo-theme", declared)));

		assertEquals(Map.of("forgejo-theme", 60L), stored.madeRoles());
		verify(guild, never()).createRole();
		assertEquals(List.of("authority.role-taken audit.authority.role-taken.description <@&60> forgejo-theme"), audit.recorded());
	}

	@Test
	void whatIsNotWrittenOfARole_StaysAsItIsInDiscord() {
		Role verified = role(60L, "Verified", true);
		when(verified.getColorRaw()).thenReturn(0x123456);
		when(verified.isHoisted()).thenReturn(true);
		when(verified.getPermissions()).thenReturn(EnumSet.of(Permission.MESSAGE_SEND));
		RoleManager manager = mock(RoleManager.class, RETURNS_SELF);
		when(verified.getManager()).thenReturn(manager);
		order.addAll(List.of(role(61L, "Members", true), verified));
		stored.madeRole("members", 61L);
		DeclaredRole declared = new DeclaredRole();
		declared.setId("60");

		layout.apply(roles(Map.of("verified", declared, "members", new DeclaredRole())));

		verify(verified, never()).getManager();
		verify(guild.modifyRolePositions(false), never()).selectPosition(any(Role.class));

		declared.setPermissions(List.of());
		layout.apply(roles(Map.of("verified", declared)));

		verify(manager).setPermissions(EnumSet.noneOf(Permission.class));
		verify(manager, never()).setName(any());
		verify(manager, never()).setColor(any(Integer.class));
		verify(manager, never()).setHoisted(false);
	}

	@Test
	void rolesWithAnOrder_AreSortedInThePlacesTheyHold() {
		Role low = role(1L, "low", true);
		Role other = role(2L, "other", true);
		Role high = role(3L, "high", true);
		order.addAll(List.of(low, other, high));
		stored.madeRole("low", 1L);
		stored.madeRole("other", 2L);
		stored.madeRole("high", 3L);
		RoleOrderAction positions = guild.modifyRolePositions(false);
		when(positions.selectPosition(any(Role.class))).thenReturn(positions);
		Map<String, DeclaredRole> declared = new LinkedHashMap<>();
		declared.put("high", ordered(1));
		declared.put("low", ordered(2));
		declared.put("other", new DeclaredRole());

		layout.apply(roles(declared));

		InOrder moves = inOrder(positions);
		moves.verify(positions).selectPosition(high);
		moves.verify(positions).selectPosition(other);
		moves.verify(positions).selectPosition(low);
	}

	@Test
	void aKeptRole_IsChangedOnlyWhereItDiffers() {
		Role anvil = role(50L, "anvil", true);
		when(anvil.getColorRaw()).thenReturn(0x123456);
		RoleManager manager = mock(RoleManager.class, RETURNS_SELF);
		when(anvil.getManager()).thenReturn(manager);
		stored.madeRole("anvil", 50L);

		layout.apply(roles(Map.of("anvil", anvil())));

		verify(manager).setColor(0xE67E22);
		verify(manager).complete();
	}

	@Test
	void aKeptRoleAsDeclared_IsLeftAlone() {
		Role anvil = role(50L, "anvil", true);
		when(anvil.getColorRaw()).thenReturn(0xE67E22);
		when(anvil.isMentionable()).thenReturn(true);
		stored.madeRole("anvil", 50L);

		layout.apply(roles(Map.of("anvil", anvil())));

		verify(anvil, never()).getManager();
	}

	@Test
	void aRoleAtOrAboveYuisOwn_IsNeitherChangedNorMoved() {
		Role admins = role(70L, "admins", false);
		stored.madeRole("admins", 70L);
		order.add(admins);

		layout.apply(roles(Map.of("admins", anvil())));

		verify(admins, never()).getManager();
		verify(guild.modifyRolePositions(false), never()).selectPosition(any(Role.class));
	}

	@Test
	void aRoleThatLeftTheFiles_WaitsForAnOperatorBeforeItIsDeleted() {
		Role old = role(80L, "old", true);
		@SuppressWarnings("unchecked")
		AuditableRestAction<Void> deletion = mock(AuditableRestAction.class, RETURNS_SELF);
		when(old.delete()).thenReturn(deletion);
		stored.madeRole("old", 80L);
		stored.madeRole("gone", 81L);

		List<RoleLayout.Leftover> leftovers = layout.leftovers(roles(Map.of()));

		assertEquals(List.of(new RoleLayout.Leftover("old", 80L, "old")), leftovers);
		assertEquals(Map.of("old", 80L), stored.madeRoles());
		verify(old, never()).delete();

		layout.delete(leftovers.getFirst(), "mira");

		verify(deletion).complete();
		assertEquals(Map.of(), stored.madeRoles());
	}

	private static DeclaredRole anvil() {
		DeclaredRole anvil = new DeclaredRole();
		anvil.setColor("#e67e22");
		anvil.setMentionable(true);

		return anvil;
	}

	private static DeclaredRole ordered(int order) {
		DeclaredRole role = new DeclaredRole();
		role.setOrder(order);

		return role;
	}

	private static Roles roles(Map<String, DeclaredRole> roles) {
		return new Roles(new LinkedHashMap<>(roles));
	}

	private Role role(long id, String name, boolean below) {
		Role role = mock(Role.class);
		when(role.getIdLong()).thenReturn(id);
		when(role.getName()).thenReturn(name);
		when(role.getAsMention()).thenReturn("<@&" + id + ">");
		when(role.getPermissions()).thenReturn(EnumSet.noneOf(Permission.class));
		when(role.getColorRaw()).thenReturn(Role.DEFAULT_COLOR_RAW);
		when(guild.getRoleById(id)).thenReturn(role);
		when(self.canInteract(role)).thenReturn(below);

		return role;
	}
}
