package me.whereareiam.yui.common.authority.access;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.SettingsReader;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.type.AccessChange;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.channel.model.config.AuthoritySettings;
import me.whereareiam.yui.api.channel.model.config.Channels;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.role.model.config.DeclaredRole;
import me.whereareiam.yui.api.role.model.config.Roles;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.authority.StoredAuthority;
import me.whereareiam.yui.common.authority.config.AuthorityTemplate;
import me.whereareiam.yui.common.authority.file.FixedChannels;
import me.whereareiam.yui.common.authority.pending.Pending;
import me.whereareiam.yui.common.authority.pending.PendingQueue;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.RequirementRoles;
import me.whereareiam.yui.common.permission.location.ScopeCondition;
import me.whereareiam.yui.common.permission.member.LanguageCondition;
import me.whereareiam.yui.common.permission.member.RoleCondition;
import me.whereareiam.yui.common.scheduler.DefaultScheduler;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.entities.ThreadMember;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.managers.channel.concrete.CategoryManager;
import net.dv8tion.jda.api.managers.channel.concrete.TextChannelManager;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.requests.restaction.pagination.ThreadMemberPaginationAction;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.io.IOException;
import java.time.Clock;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Keeping a channel: its entries bound like any {@code requires:} list, and one check writing an overwrite for each
 * member who passes, or for each role that stands for an entry, keeping {@code @everyone} out and Yui in; a private
 * thread gets its members instead; and a member's level is the highest of the entries that let them in.
 */
class DefaultChannelAccessTest {
	private static final long GUILD = 1L;
	private static final long CHANNEL = 10L;
	private static final long THREAD = 20L;
	private static final long SELF = 100L;
	private static final long ANNA = 7L;
	private static final long BORIS = 8L;
	private static final long RUSSIAN = 300L;
	private static final long VERIFIED = 400L;
	private static final long CATEGORY = 500L;

	private Configura configura;
	private StoredAuthority stored;
	private PendingQueue pending;
	private DefaultScheduler scheduler;
	private AuthorityWorker worker;
	private InMemoryFluctlightService fluctlights;
	private Guild guild;
	private TextChannel channel;
	private TextChannelManager manager;
	private Role everyone;
	private final Map<String, DeclaredRole> declared = new LinkedHashMap<>();
	private Conditions conditions;
	private DefaultChannelAccess access;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
		conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(),
				List.of(new LanguageCondition(), new ScopeCondition(), new RoleCondition(MappedAtlas.empty())));
		stored = new StoredAuthority();
		pending = new PendingQueue(event -> {});
		scheduler = DefaultScheduler.start(Clock.systemUTC());
		worker = new AuthorityWorker(scheduler);
		fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);

		guild = mock(Guild.class);
		everyone = mock(Role.class);
		when(everyone.getIdLong()).thenReturn(GUILD);
		when(guild.getPublicRole()).thenReturn(everyone);
		SelfMember self = mock(SelfMember.class);
		when(self.getIdLong()).thenReturn(SELF);
		when(guild.getSelfMember()).thenReturn(self);
		Member anna = member(ANNA, DiscordLocale.RUSSIAN);
		Member boris = member(BORIS, DiscordLocale.GERMAN);
		when(guild.getMembers()).thenReturn(List.of(self, anna, boris));
		when(guild.getMemberById(ANNA)).thenReturn(anna);
		when(guild.getMemberById(BORIS)).thenReturn(boris);

		channel = mock(TextChannel.class);
		manager = mock(TextChannelManager.class, RETURNS_SELF);
		when(channel.getIdLong()).thenReturn(CHANNEL);
		when(channel.getName()).thenReturn("s-help-ru");
		when(channel.getManager()).thenReturn(manager);
		when(channel.getMemberPermissionOverrides()).thenReturn(List.of());
		when(guild.getGuildChannelById(CHANNEL)).thenReturn(channel);

		access = access(new AuthorityTemplate(configura).supply(new AuthoritySettings()));
	}

	@AfterEach
	void tearDown() {
		scheduler.close();
	}

	@Test
	void keep_WritesAnOverwriteForEachMemberWhoPasses() throws IOException {
		access.keep(CHANNEL, "channels.channels.s-help-ru.access", List.of(entry(AccessLevel.WRITE, "- language: ru")));
		settle();

		verify(manager).putMemberPermissionOverride(eq(ANNA), eq(AccessLevel.WRITE.getPermissions()), eq(Set.of()));
		verify(manager, never()).putMemberPermissionOverride(eq(BORIS), anyCollection(), anyCollection());
		verify(manager).putRolePermissionOverride(eq(GUILD), anyCollection(), eq(EnumSet.of(Permission.VIEW_CHANNEL)));
		verify(manager).putMemberPermissionOverride(eq(SELF), anyCollection(), anyCollection());
		assertEquals(Set.of(ANNA), stored.overwrites(CHANNEL));
	}

	@Test
	void yuisOwnOverwrite_LeavesOutWhatOnlyAnAdministratorMayWrite() throws IOException {
		access.keep(CHANNEL, "channels.channels.s-help-ru.access", List.of(entry(AccessLevel.WRITE, "- language: ru")));
		settle();

		verify(manager).putMemberPermissionOverride(eq(SELF), argThat(allowed -> allowed.contains(Permission.VIEW_CHANNEL)
				&& allowed.contains(Permission.MANAGE_CHANNEL) && !allowed.contains(Permission.MANAGE_PERMISSIONS)), eq(Set.of()));
	}

	@Test
	void theEveryoneOverwrite_KeepsOutWithoutTakingWhatWriteGives() throws IOException {
		PermissionOverride before = mock(PermissionOverride.class);
		when(before.getAllowed()).thenReturn(EnumSet.noneOf(Permission.class));
		when(before.getDenied()).thenReturn(EnumSet.of(Permission.MESSAGE_SEND_POLLS));
		when(channel.getPermissionOverride(everyone)).thenReturn(before);

		access.keep(CHANNEL, "channels.channels.russian.access", List.of(entry(AccessLevel.WRITE, "- language: ru")));
		settle();

		verify(manager).putRolePermissionOverride(GUILD, EnumSet.noneOf(Permission.class),
				EnumSet.of(Permission.MESSAGE_SEND_POLLS, Permission.VIEW_CHANNEL));
		verify(manager).putMemberPermissionOverride(eq(ANNA), argThat(allowed -> allowed.containsAll(Set.of(
				Permission.USE_APPLICATION_COMMANDS, Permission.MESSAGE_SEND_POLLS, Permission.MESSAGE_EXT_STICKER))), eq(Set.of()));
	}

	@Test
	void aMemberWhoNoLongerPasses_LosesTheOverwriteYuiWrote() throws IOException {
		stored.wroteOverwrites(CHANNEL, Set.of(BORIS));
		PermissionOverride boris = override(BORIS, AccessLevel.WRITE.getPermissions());
		overwrites(boris);

		access.keep(CHANNEL, "channels.channels.s-help-ru.access", List.of(entry(AccessLevel.WRITE, "- language: ru")));
		settle();

		verify(manager).removePermissionOverride(BORIS);
		assertEquals(Set.of(ANNA), stored.overwrites(CHANNEL));
	}

	@Test
	void tooManyLosingAccessAtOnce_Waits() throws IOException {
		AuthoritySettings strict = new AuthorityTemplate(configura).supply(new AuthoritySettings());
		strict.setMassTake(0);
		stored.wroteOverwrites(CHANNEL, Set.of(BORIS));
		PermissionOverride boris = override(BORIS, AccessLevel.WRITE.getPermissions());
		overwrites(boris);

		access(strict).keep(CHANNEL, "channels.channels.s-help-ru.access", List.of(entry(AccessLevel.WRITE, "- language: ru")));
		settle();

		verify(manager, never()).removePermissionOverride(anyLong());
		assertEquals(List.of(new Pending.Take(CHANNEL, "s-help-ru", Set.of(BORIS), Set.of())), pending.waiting());
		assertTrue(stored.overwrites(CHANNEL).contains(BORIS));
	}

	@Test
	void anEntryForEveryone_IsTheEveryoneOverwrite() throws IOException {
		access.keep(CHANNEL, "rooms:rooms.10.access", List.of(
				new AccessEntry(AccessLevel.VOICE, Requirements.none(), null, null),
				entry(AccessLevel.MODERATE, "- language: ru")
		));
		settle();

		verify(manager).putRolePermissionOverride(GUILD, AccessLevel.VOICE.getPermissions(), Set.of());
		verify(manager, never()).putMemberPermissionOverride(eq(BORIS), anyCollection(), anyCollection());
		verify(manager).putMemberPermissionOverride(eq(ANNA), eq(AccessLevel.MODERATE.getPermissions()), eq(Set.of()));
	}

	@Test
	void whatEveryoneIsDenied_YuiKeeps() throws IOException {
		Set<Permission> denied = EnumSet.of(Permission.MESSAGE_SEND_IN_THREADS, Permission.MESSAGE_ADD_REACTION);

		access.keep(CHANNEL, "channels.categories.news.access",
				List.of(new AccessEntry(AccessLevel.READ, Requirements.none(), null, denied)));
		settle();

		verify(manager).putRolePermissionOverride(GUILD, AccessLevel.READ.getPermissions(), denied);
		verify(manager).putMemberPermissionOverride(eq(SELF), argThat(allowed -> allowed.containsAll(denied)
				&& allowed.contains(Permission.MANAGE_CHANNEL)), eq(Set.of()));
	}

	@Test
	void aChosenChange_TakesAtOnce() throws IOException {
		AuthoritySettings strict = new AuthorityTemplate(configura).supply(new AuthoritySettings());
		strict.setMassTake(0);
		stored.wroteOverwrites(CHANNEL, Set.of(BORIS));
		PermissionOverride boris = override(BORIS, AccessLevel.WRITE.getPermissions());
		overwrites(boris);

		access(strict).keep(CHANNEL, "rooms:rooms.10.access", List.of(entry(AccessLevel.WRITE, "- language: ru")), AccessChange.CHOSEN);
		settle();

		verify(manager).removePermissionOverride(BORIS);
		assertTrue(pending.waiting().isEmpty());
	}

	@Test
	void anEntryARoleStandsFor_IsTheRolesOverwriteAndTakesTheMembersItCovers() throws IOException {
		Role russian = russianRole();
		Member anna = guild.getMemberById(ANNA);
		when(anna.getRoles()).thenReturn(List.of(russian));
		stored.wroteOverwrites(CHANNEL, Set.of(ANNA));
		PermissionOverride own = override(ANNA, AccessLevel.WRITE.getPermissions());
		overwrites(own);

		access.keep(CHANNEL, "channels.channels.s-help-ru.access", List.of(entry(AccessLevel.WRITE, "- language: ru")));
		settle();

		verify(manager).putRolePermissionOverride(RUSSIAN, AccessLevel.WRITE.getPermissions(), Set.of());
		verify(manager).removePermissionOverride(ANNA);
		assertEquals(Set.of(RUSSIAN), stored.roleOverwrites(CHANNEL));
		assertEquals(Set.of(), stored.overwrites(CHANNEL));
		assertTrue(pending.waiting().isEmpty());
	}

	@Test
	void anEntryOfTwoConditions_IsLaidOverTheEntryOfOne_AndItsMembersMoveToRolesWithoutWaiting() throws IOException {
		AuthoritySettings strict = new AuthorityTemplate(configura).supply(new AuthoritySettings());
		strict.setMassTake(0);
		Role russian = russianRole();
		Role verified = verifiedRole();
		Member anna = guild.getMemberById(ANNA);
		when(anna.getRoles()).thenReturn(List.of(russian, verified));
		when(guild.getMembersWithRoles(russian)).thenReturn(List.of(anna));
		when(guild.getMembersWithRoles(verified)).thenReturn(List.of(anna));
		stored.wroteOverwrites(CHANNEL, Set.of(ANNA));
		overwrites(override(ANNA, AccessLevel.WRITE.getPermissions()));

		access(strict).keep(CHANNEL, "channels.channels.russian.access", List.of(
				entry(AccessLevel.READ, "- language: ru"),
				entry(AccessLevel.WRITE, "- language: ru\n- role: \"" + VERIFIED + "\"")));
		settle();

		EnumSet<Permission> layer = EnumSet.copyOf(AccessLevel.WRITE.getPermissions());
		layer.removeAll(AccessLevel.READ.getPermissions());
		verify(manager).putRolePermissionOverride(RUSSIAN, AccessLevel.READ.getPermissions(), Set.of());
		verify(manager).putRolePermissionOverride(VERIFIED, layer, Set.of());
		verify(manager).removePermissionOverride(ANNA);
		assertTrue(pending.waiting().isEmpty());
		assertEquals(Set.of(RUSSIAN, VERIFIED), stored.roleOverwrites(CHANNEL));
	}

	@Test
	void aCategory_IsLaidOverTheSameWay() throws IOException {
		russianRole();
		verifiedRole();
		Category category = mock(Category.class);
		CategoryManager categories = mock(CategoryManager.class, RETURNS_SELF);
		when(category.getIdLong()).thenReturn(CATEGORY);
		when(category.getName()).thenReturn("russian");
		when(category.getManager()).thenReturn(categories);
		when(category.getMemberPermissionOverrides()).thenReturn(List.of());
		when(guild.getGuildChannelById(CATEGORY)).thenReturn(category);

		access.keep(CATEGORY, "channels.categories.russian.access", List.of(
				entry(AccessLevel.READ, "- language: ru"),
				entry(AccessLevel.WRITE, "- language: ru\n- role: \"" + VERIFIED + "\"")));
		settle();

		EnumSet<Permission> layer = EnumSet.copyOf(AccessLevel.WRITE.getPermissions());
		layer.removeAll(AccessLevel.READ.getPermissions());
		verify(categories).putRolePermissionOverride(RUSSIAN, AccessLevel.READ.getPermissions(), Set.of());
		verify(categories).putRolePermissionOverride(VERIFIED, layer, Set.of());
	}

	@Test
	void aMemberWhoPassesWithoutTheRole_KeepsAnOverwriteOfTheirOwn() throws IOException {
		russianRole();

		access.keep(CHANNEL, "channels.channels.s-help-ru.access", List.of(entry(AccessLevel.WRITE, "- language: ru")));
		settle();

		verify(manager).putRolePermissionOverride(RUSSIAN, AccessLevel.WRITE.getPermissions(), Set.of());
		verify(manager).putMemberPermissionOverride(eq(ANNA), eq(AccessLevel.WRITE.getPermissions()), eq(Set.of()));
	}

	@Test
	void anEntryOfTwoConditions_StaysPerMember() throws IOException {
		Role russian = russianRole();
		when(guild.getMemberById(ANNA).getRoles()).thenReturn(List.of(russian));

		access.keep(CHANNEL, "channels.channels.s-help-ru.access",
				List.of(entry(AccessLevel.WRITE, "- language: ru\n- language: [ru, de]")));
		settle();

		verify(manager, never()).putRolePermissionOverride(eq(RUSSIAN), anyCollection(), anyCollection());
		verify(manager).putMemberPermissionOverride(eq(ANNA), eq(AccessLevel.WRITE.getPermissions()), eq(Set.of()));
	}

	@Test
	void aChannelThatWouldPassDiscordsLimit_StaysAsItIs() throws IOException {
		List<PermissionOverride> full = LongStream.range(1000, 1099)
				.mapToObj(id -> override(id, Set.of(Permission.VIEW_CHANNEL)))
				.toList();
		when(channel.getPermissionOverrides()).thenReturn(full);

		access.keep(CHANNEL, "channels.channels.s-help-ru.access", List.of(entry(AccessLevel.WRITE, "- language: ru")));
		settle();

		verify(manager, never()).putMemberPermissionOverride(anyLong(), anyCollection(), anyCollection());
		verify(manager, never()).putRolePermissionOverride(anyLong(), anyCollection(), anyCollection());
		assertTrue(stored.overwrites(CHANNEL).isEmpty());
	}

	@Test
	void anEntryAboutAnInteraction_CannotBeKept() {
		assertThrows(ConditionException.class, () ->
				access.keep(CHANNEL, "channels.channels.s-help-ru.access", List.of(entry(AccessLevel.READ, "- scope: guild"))));
	}

	@Test
	void aPrivateThread_GetsTheMembersWhoWriteAndLosesThoseYuiAddedWhoNoLongerPass() throws IOException {
		ThreadChannel thread = thread(List.of(BORIS));
		stored.wroteOverwrites(THREAD, Set.of(BORIS));

		access.keep(THREAD, "tickets:tickets.topics.socialismus.access", List.of(entry(AccessLevel.WRITE, "- language: ru")),
				AccessChange.CHOSEN);
		settle();

		verify(thread).addThreadMemberById(ANNA);
		verify(thread).removeThreadMemberById(BORIS);
		assertEquals(Set.of(ANNA), stored.overwrites(THREAD));
	}

	@Test
	void aReadEntry_LetsNobodyIntoAPrivateThread() throws IOException {
		ThreadChannel thread = thread(List.of());

		access.keep(THREAD, "tickets:tickets.topics.socialismus.access", List.of(entry(AccessLevel.READ, "- language: ru")));
		settle();

		verify(thread, never()).addThreadMemberById(anyLong());
		assertTrue(stored.overwrites(THREAD).isEmpty());
	}

	@Test
	void level_IsTheHighestLevelOfTheEntriesThatLetTheMemberIn() throws IOException {
		access.keep(CHANNEL, "tickets:tickets.topics.socialismus.access", List.of(
				entry(AccessLevel.WRITE, "- language: [ru, de]"),
				entry(AccessLevel.MODERATE, "- language: ru")
		));

		assertEquals(Optional.of(AccessLevel.MODERATE), access.level(CHANNEL, ANNA).join());
		assertEquals(Optional.of(AccessLevel.WRITE), access.level(CHANNEL, BORIS).join());
		assertEquals(Optional.empty(), access.level(11L, ANNA).join());
	}

	@Test
	void releaseAll_LetsGoOfOnePluginsChannels() throws IOException {
		access.keep(CHANNEL, "channels.channels.s-help-ru.access", List.of(entry(AccessLevel.READ, "- language: ru")));
		access.keep(11L, "rooms:rooms.11.access", List.of(entry(AccessLevel.VOICE, "- language: ru")));
		access.keep(12L, "tickets:tickets.12.access", List.of(entry(AccessLevel.WRITE, "- language: ru")));

		access.releaseAll("rooms");

		assertTrue(access.keeps(CHANNEL));
		assertFalse(access.keeps(11L));
		assertTrue(access.keeps(12L));
		assertEquals(Set.of(CHANNEL), access.declared());
	}

	@SuppressWarnings("unchecked")
	private ThreadChannel thread(List<Long> members) {
		ThreadChannel thread = mock(ThreadChannel.class);
		when(thread.getIdLong()).thenReturn(THREAD);
		when(thread.getName()).thenReturn("42-mara");
		List<ThreadMember> present = members.stream().map(id -> {
			ThreadMember member = mock(ThreadMember.class);
			when(member.getIdLong()).thenReturn(id);
			return member;
		}).toList();
		ThreadMemberPaginationAction retrieval = mock(ThreadMemberPaginationAction.class);
		when(retrieval.complete()).thenReturn(present);
		when(thread.retrieveThreadMembers()).thenReturn(retrieval);
		when(thread.addThreadMemberById(anyLong())).thenReturn(mock(RestAction.class));
		when(thread.removeThreadMemberById(anyLong())).thenReturn(mock(RestAction.class));
		when(guild.getGuildChannelById(THREAD)).thenReturn(thread);

		return thread;
	}

	private DefaultChannelAccess access(AuthoritySettings file) {
		KeptChannels kept = new KeptChannels(conditions);
		AccessWriter writer = new AccessWriter(stored, pending);
		FixedHomeGuild home = new FixedHomeGuild(guild);
		DefaultRequirementChecks requirements = new DefaultRequirementChecks(home, fluctlights);
		SettingsReader settings = new PermissionConfiguration().conditionSettings(configura);
		RequirementRoles roles = new RequirementRoles(conditions, settings, MappedAtlas.empty().with("russian", DiscordKind.ROLE, RUSSIAN),
				declaredRoles());
		ChannelState state = new ChannelState(roles, writer);
		AccessChecks checks = new AccessChecks(home, new FixedAuthority(file), requirements, kept, state, writer, worker);

		ChannelEntries entries = new ChannelEntries(new FixedChannels(new Channels()), stored, home);

		return new DefaultChannelAccess(kept, entries, checks, writer, worker);
	}

	// The roles as they are declared at that moment.
	private ObjectProvider<Roles> declaredRoles() {
		return new ObjectProvider<>() {
			@Override
			public @NotNull Roles getObject() {
				return new Roles(declared);
			}
		};
	}

	// Verified members hold a role, which the guild has.
	private Role verifiedRole() {
		Role role = mock(Role.class);
		when(role.getIdLong()).thenReturn(VERIFIED);
		when(guild.getRoleById(VERIFIED)).thenReturn(role);

		return role;
	}

	// A role is given to who speaks Russian, which the guild has.
	private Role russianRole() throws IOException {
		DeclaredRole russian = new DeclaredRole();
		russian.setWhen(configura.mapper().readValue("- language: ru", Requirements.class));
		declared.put("russian", russian);
		Role role = mock(Role.class);
		when(role.getIdLong()).thenReturn(RUSSIAN);
		when(guild.getRoleById(RUSSIAN)).thenReturn(role);

		return role;
	}

	private void settle() {
		worker.call("wait for the checks", () -> null);
	}

	private AccessEntry entry(AccessLevel level, String requires) throws IOException {
		return new AccessEntry(level, configura.mapper().readValue(requires, Requirements.class), null, null);
	}

	private Member member(long id, DiscordLocale language) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(id);
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(id);
		when(member.getUser()).thenReturn(user);
		when(member.getGuild()).thenReturn(guild);
		fluctlights.put(Fluctlight.builder().user(user).primaryLanguage(language).build());
		return member;
	}

	// The channel's overwrites, all of members.
	private void overwrites(PermissionOverride... overrides) {
		when(channel.getMemberPermissionOverrides()).thenReturn(List.of(overrides));
		when(channel.getPermissionOverrides()).thenReturn(List.of(overrides));
	}

	private static PermissionOverride override(long member, Set<Permission> allow) {
		PermissionOverride override = mock(PermissionOverride.class);
		when(override.getIdLong()).thenReturn(member);
		when(override.getAllowed()).thenReturn(allow.isEmpty() ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(allow));
		when(override.getDenied()).thenReturn(EnumSet.noneOf(Permission.class));
		return override;
	}
}
