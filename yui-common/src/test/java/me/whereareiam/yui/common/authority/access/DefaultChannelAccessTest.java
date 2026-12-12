package me.whereareiam.yui.common.authority.access;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.channels.AuthoritySettings;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.authority.AccessChange;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.common.authority.StoredAuthority;
import me.whereareiam.yui.common.authority.pending.Pending;
import me.whereareiam.yui.common.authority.pending.PendingQueue;
import me.whereareiam.yui.common.config.ConfiguraConfiguration;
import me.whereareiam.yui.common.config.template.AuthorityTemplate;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.type.interaction.ScopeCondition;
import me.whereareiam.yui.common.permission.type.member.LanguageCondition;
import me.whereareiam.yui.common.scheduler.DefaultScheduler;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.SelfMember;
import net.dv8tion.jda.api.entities.ThreadMember;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.managers.channel.concrete.TextChannelManager;
import net.dv8tion.jda.api.requests.RestAction;
import net.dv8tion.jda.api.requests.restaction.pagination.ThreadMemberPaginationAction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Keeping a channel: its entries bound like any {@code requires:} list, and one check writing an overwrite for each
 * member who passes, keeping {@code @everyone} out and Yui in; a private thread gets its members instead; and a
 * member's level is the highest of the entries that let them in.
 */
class DefaultChannelAccessTest {
	private static final long GUILD = 1L;
	private static final long CHANNEL = 10L;
	private static final long THREAD = 20L;
	private static final long SELF = 100L;
	private static final long ANNA = 7L;
	private static final long BORIS = 8L;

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
	private Conditions conditions;
	private DefaultChannelAccess access;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
		conditions = new PermissionConfiguration().conditions(configura, List.of(new LanguageCondition(), new ScopeCondition()));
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
	void aMemberWhoNoLongerPasses_LosesTheOverwriteYuiWrote() throws IOException {
		stored.wroteOverwrites(CHANNEL, Set.of(BORIS));
		PermissionOverride boris = override(BORIS, AccessLevel.WRITE.getPermissions());
		when(channel.getMemberPermissionOverrides()).thenReturn(List.of(boris));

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
		when(channel.getMemberPermissionOverrides()).thenReturn(List.of(boris));

		access(strict).keep(CHANNEL, "channels.channels.s-help-ru.access", List.of(entry(AccessLevel.WRITE, "- language: ru")));
		settle();

		verify(manager, never()).removePermissionOverride(anyLong());
		assertEquals(List.of(new Pending.Take(CHANNEL, "s-help-ru", Set.of(BORIS))), pending.waiting());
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
	void aChosenChange_TakesAtOnce() throws IOException {
		AuthoritySettings strict = new AuthorityTemplate(configura).supply(new AuthoritySettings());
		strict.setMassTake(0);
		stored.wroteOverwrites(CHANNEL, Set.of(BORIS));
		PermissionOverride boris = override(BORIS, AccessLevel.WRITE.getPermissions());
		when(channel.getMemberPermissionOverrides()).thenReturn(List.of(boris));

		access(strict).keep(CHANNEL, "rooms:rooms.10.access", List.of(entry(AccessLevel.WRITE, "- language: ru")), AccessChange.CHOSEN);
		settle();

		verify(manager).removePermissionOverride(BORIS);
		assertTrue(pending.waiting().isEmpty());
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
		AccessChecks checks = new AccessChecks(home, new FixedAuthority(file), requirements, kept, writer, worker);

		return new DefaultChannelAccess(kept, checks, writer, worker);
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

	private static PermissionOverride override(long member, Set<Permission> allow) {
		PermissionOverride override = mock(PermissionOverride.class);
		when(override.getIdLong()).thenReturn(member);
		when(override.getAllowed()).thenReturn(allow.isEmpty() ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(allow));
		when(override.getDenied()).thenReturn(EnumSet.noneOf(Permission.class));
		return override;
	}
}
