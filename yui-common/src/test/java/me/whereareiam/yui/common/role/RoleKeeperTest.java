package me.whereareiam.yui.common.role;

import me.whereareiam.conditia.ConditionScope;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.conditia.result.Outcome;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.role.model.config.DeclaredRole;
import me.whereareiam.yui.api.role.model.config.Roles;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.fact.FactSources;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.member.JoinedCondition;
import me.whereareiam.yui.common.permission.member.LanguageCondition;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import net.dv8tion.jda.api.requests.restaction.CacheRestAction;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Roles are given and taken by their {@code when}: those that follow a changed fact, every one for a joining member, and
 * none whose conditions cannot be checked.
 */
class RoleKeeperTest {
	private static final long MEMBER = 42L;
	private static final Map<String, Long> IDS = Map.of("german", 1L, "verified", 2L, "both", 3L, "staff", 4L);

	private final Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
	private final Conditions conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(),
			List.of(new LanguageCondition(), new JoinedCondition()));
	private final Set<Long> verified = new HashSet<>();
	private final Set<Role> held = new HashSet<>();
	private final Map<String, Role> roles = new LinkedHashMap<>();
	private ConditionScope plugin;
	private RoleConditions followed;
	private RoleKeeper keeper;

	@BeforeEach
	void setUp() throws IOException {
		plugin = conditions.scope("onboarding");
		plugin.register(new Verified(verified));
		FixedHomeGuild home = new FixedHomeGuild(guild());
		followed = new RoleConditions(conditions, new FactSources(List.of(new Source("language"), new Source("onboarding:verified"))),
				new DefaultRequirementChecks(home, new InMemoryFluctlightService(DiscordLocale.GERMAN)));
		RoleChangeEntry entry = new RoleChangeEntry(new KeyTextService(), new RecordingAuditService(), new PlainEmbeds());
		keeper = new RoleKeeper(home, followed, new RoleWriter(atlas(), entry));
		followed.bind(declared(Map.of(
				"german", "[ { language: de } ]",
				"verified", "[ { onboarding:verified: true } ]",
				"both", "[ { language: de }, { onboarding:verified: true } ]"
		)));
	}

	@Test
	void aChangedFact_GivesAndTakesTheRolesThatFollowIt() {
		held.add(roles.get("verified"));

		keeper.onFactChanged(new FactChangedEvent(MEMBER, "language"));
		assertEquals(Set.of(roles.get("german"), roles.get("verified")), held);

		keeper.onFactChanged(new FactChangedEvent(MEMBER, "onboarding:verified"));
		assertEquals(Set.of(roles.get("german")), held);
	}

	@Test
	void aRoleOfTwoConditions_IsHeldWhileBothHold() {
		verified.add(MEMBER);
		keeper.onFactChanged(new FactChangedEvent(MEMBER, "onboarding:verified"));
		assertTrue(held.contains(roles.get("both")));

		verified.clear();
		keeper.onFactChanged(new FactChangedEvent(MEMBER, "onboarding:verified"));
		assertEquals(Set.of(), held);
	}

	@Test
	void aJoiningMember_GetsEveryRoleTheyPass_AndNoneWithoutAWhen() {
		verified.add(MEMBER);

		keeper.restore(MEMBER).join();

		assertEquals(Set.of(roles.get("german"), roles.get("verified"), roles.get("both")), held);
	}

	@Test
	void restoreAll_ChecksEveryNonBotMember() {
		verified.add(MEMBER);

		keeper.restoreAll().join();

		assertEquals(Set.of(roles.get("german"), roles.get("verified"), roles.get("both")), held);
	}

	@Test
	void enforce_RestoresARemovedWhenRoleAndIgnoresOthers() {
		verified.add(MEMBER);
		held.add(roles.get("staff"));

		keeper.enforce(MEMBER, List.of(IDS.get("german"))).join();
		assertEquals(Set.of(roles.get("german"), roles.get("staff")), held);

		keeper.enforce(MEMBER, List.of(IDS.get("staff"))).join();
		assertEquals(Set.of(roles.get("german"), roles.get("staff")), held);
	}

	@Test
	void aRoleWhoseConditionIsGone_IsLeftAsItIs() {
		held.addAll(List.of(roles.get("verified"), roles.get("staff")));
		plugin.close();

		keeper.restore(MEMBER).join();

		assertEquals(Set.of(roles.get("german"), roles.get("verified"), roles.get("staff")), held);
	}

	@Test
	void aConditionYuiIsNotToldAbout_IsRefusedWithItsPath_AndThoseBeforeStay() throws IOException {
		Roles joined = declared(Map.of("german", "[ { language: de }, { joined: 7d } ]"));

		ConditionException refused = assertThrows(ConditionException.class, () -> followed.bind(joined));

		assertEquals("roles/: german.when[1].joined", refused.getPath());
		assertEquals(List.of("german", "both").stream().sorted().toList(), followed.following("language").stream().sorted().toList());
	}

	@Test
	void anEmptyWhen_IsRefused() throws IOException {
		Roles empty = declared(Map.of("german", "[]"));

		assertThrows(ConditionException.class, () -> followed.bind(empty));
	}

	private Roles declared(Map<String, String> when) throws IOException {
		Map<String, DeclaredRole> declared = new LinkedHashMap<>();
		for (String key : IDS.keySet()) {
			DeclaredRole role = new DeclaredRole();
			if (when.containsKey(key)) role.setWhen(configura.mapper().readValue(when.get(key), Requirements.class));
			declared.put(key, role);
		}

		return new Roles(declared);
	}

	private static MappedAtlas atlas() {
		MappedAtlas atlas = MappedAtlas.empty();
		for (Map.Entry<String, Long> role : IDS.entrySet()) atlas = atlas.with(role.getKey(), DiscordKind.ROLE, role.getValue());

		return atlas;
	}

	// Yui's guild with the member and the roles, whose changes the member's roles follow.
	@SuppressWarnings("unchecked")
	private Guild guild() {
		Guild guild = mock(Guild.class);
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(MEMBER);
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(MEMBER);
		when(member.getUser()).thenReturn(user);
		when(member.getGuild()).thenReturn(guild);
		when(member.getRoles()).thenAnswer(call -> List.copyOf(held));
		CacheRestAction<Member> retrieval = mock(CacheRestAction.class);
		when(retrieval.submit()).thenReturn(CompletableFuture.completedFuture(member));
		when(guild.retrieveMemberById(MEMBER)).thenReturn(retrieval);
		when(guild.getMembers()).thenReturn(List.of(member));
		IDS.forEach((key, id) -> {
			Role role = mock(Role.class);
			when(role.getName()).thenReturn(key);
			when(role.getAsMention()).thenReturn("<@&" + id + ">");
			when(guild.getRoleById(id)).thenReturn(role);
			roles.put(key, role);
		});
		AuditableRestAction<Void> done = mock(AuditableRestAction.class);
		when(done.reason(any())).thenReturn(done);
		when(done.submit()).thenReturn(CompletableFuture.completedFuture(null));
		when(guild.addRoleToMember(any(Member.class), any(Role.class))).thenAnswer(call -> {
			held.add(call.getArgument(1));
			return done;
		});
		when(guild.removeRoleFromMember(any(Member.class), any(Role.class))).thenAnswer(call -> {
			held.remove(call.<Role>getArgument(1));
			return done;
		});

		return guild;
	}

	private record Source(String fact) implements FactSource {
		@Override
		public void forget(long member) {
		}
	}

	/** A plugin's condition: {@code onboarding:verified: true}. */
	private record Verified(Set<Long> members) implements ConditionType.Single<Actor, Boolean> {
		@Override
		public @NotNull String name() {
			return "verified";
		}

		@Override
		public @NotNull Class<Actor> subject() {
			return Actor.class;
		}

		@Override
		public @NotNull Class<Boolean> settings() {
			return Boolean.class;
		}

		@Override
		public @NotNull Outcome holds(@NotNull Actor subject, @NotNull Boolean settings) {
			return Outcome.when(members.contains(subject.getUser().getIdLong()) == settings);
		}
	}
}
