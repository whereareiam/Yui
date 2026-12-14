package me.whereareiam.yui.common.permission;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.Audiences;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.Location;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.config.ConfiguraConfiguration;
import me.whereareiam.yui.common.config.provider.LanguagesProvider;
import me.whereareiam.yui.common.config.template.AudiencesTemplate;
import me.whereareiam.yui.common.permission.type.location.ChannelTypeCondition;
import me.whereareiam.yui.common.permission.type.location.ScopeCondition;
import me.whereareiam.yui.common.permission.type.member.LanguageCondition;
import me.whereareiam.yui.common.permission.type.member.PermissionCondition;
import me.whereareiam.yui.common.permission.type.member.RoleCondition;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.interactions.Interaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A command's {@code requires:} as Yui binds and checks it: Conditia with Yui's core types and audiences.
 */
class PermissionConfigurationTest {
	private static final MappedAtlas ATLAS = MappedAtlas.empty().with("staff", DiscordKind.ROLE, 10L, 11L);

	private Configura configura;
	private Conditions conditions;

	@BeforeEach
	void setUp() {
		configura = ConfiguraConfiguration.build(ConfigurationType.YAML, () -> ATLAS);
		conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(), List.of(
				new PermissionCondition(), new RoleCondition(ATLAS), new LanguageCondition(new LanguagesProvider()),
				new ScopeCondition(), new ChannelTypeCondition()
		));
		Audiences audiences = new AudiencesTemplate(configura).supply(new Audiences());
		audiences.all().forEach(conditions::name);
	}

	@Test
	void clear_LetsAModeratorInAGuildTextChannel() throws IOException {
		DeferredPlace clear = place("""
				- audience: moderator
				- scope: guild
				- channel-type: [text, thread]
				""");

		assertTrue(check(clear, member(Permission.MODERATE_MEMBERS), ChannelType.TEXT).passed());
	}

	@Test
	void clear_StopsAMemberWithoutThePermission() throws IOException {
		Verdict verdict = check(place("- audience: moderator"), member(), ChannelType.TEXT);

		Verdict.Failed failed = assertInstanceOf(Verdict.Failed.class, verdict);
		assertTrue(failed.path().startsWith("commands.test.requires[0].audience"));
	}

	@Test
	void anOperator_IsAModeratorToo() throws IOException {
		assertTrue(check(place("- audience: moderator"), member(Permission.MANAGE_SERVER), ChannelType.TEXT).passed());
	}

	@Test
	void channelTypes_AreReadInAnyCase() throws IOException {
		assertTrue(check(place("- channel-type: THREAD"), member(), ChannelType.GUILD_PUBLIC_THREAD).passed());
	}

	@Test
	void language_AsksTheActorsLanguages() throws IOException {
		assertTrue(check(place("- language: [de, fr]"), member(), ChannelType.TEXT).passed());
	}

	@Test
	void role_ANameHoldsWithAnyOfItsRoles() throws IOException {
		DeferredPlace staff = place("- role: staff");

		assertTrue(check(staff, member(11L), ChannelType.TEXT).passed());
		assertFalse(check(staff, member(12L), ChannelType.TEXT).passed());
	}

	@Test
	void role_ANameAtlasDoesNotKnow_StopsBinding() {
		assertThrows(ConditionException.class, () -> place("- role: moderators"));
	}

	@Test
	void anUnknownType_StopsBinding() {
		assertThrows(ConditionException.class, () -> place("- owns: product"));
	}

	@Test
	void aTimeAcrossMidnight_HoldsInTheServersZone() throws IOException {
		String night = "- time: { from: \"23:00\", to: \"06:00\" }";

		assertTrue(holdsInBerlin(night, "2026-12-14T04:29:00Z"));
		assertFalse(holdsInBerlin(night, "2026-12-14T05:29:00Z"));
		assertTrue(holdsInBerlin(night, "2026-12-13T22:30:00Z"));
	}

	@Test
	void aDate_TurnsAtTheServersMidnight() throws IOException {
		String christmas = "- date: { from: 2026-12-25, to: 2026-12-26 }";

		assertTrue(holdsInBerlin(christmas, "2026-12-24T23:30:00Z"));
		assertFalse(holdsInBerlin(christmas, "2026-12-24T22:30:00Z"));
		assertFalse(holdsInBerlin(christmas, "2026-12-26T23:30:00Z"));
	}

	// Whether the requires holds at the instant, with the server in Berlin.
	private boolean holdsInBerlin(String yaml, String instant) throws IOException {
		Clock berlin = Clock.fixed(Instant.parse(instant), ZoneId.of("Europe/Berlin"));
		Conditions zoned = new PermissionConfiguration().conditions(configura, berlin, List.of());
		Requirements requires = configura.mapper().readValue(yaml, Requirements.class);
		DeferredPlace place = zoned.deferredPlace("commands.test.requires", requires, PermissionParts.ACTOR, PermissionParts.LOCATION);

		return check(place, member(), ChannelType.TEXT).passed();
	}

	private DeferredPlace place(String yaml) throws IOException {
		Requirements requires = configura.mapper().readValue(yaml, Requirements.class);

		return conditions.deferredPlace("commands.test.requires", requires, PermissionParts.ACTOR, PermissionParts.LOCATION);
	}

	private static Verdict check(DeferredPlace place, Member member, ChannelType type) {
		Interaction interaction = mock(Interaction.class);
		MessageChannelUnion channel = mock(MessageChannelUnion.class);
		when(channel.getType()).thenReturn(type);
		when(interaction.getChannel()).thenReturn(channel);
		when(interaction.isFromGuild()).thenReturn(true);

		User user = mock(User.class);
		Fluctlight fluctlight = Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.GERMAN).build();
		Actor actor = new Actor(user, member, fluctlight);

		return place.check(Situation.of(PermissionParts.ACTOR, actor).and(PermissionParts.LOCATION, Location.of(interaction)))
				.toCompletableFuture().join();
	}

	private static Member member(Permission... permissions) {
		Member member = mock(Member.class);
		Set<Permission> held = Set.of(permissions);
		when(member.hasPermission(anyCollection())).thenAnswer(call -> held.containsAll(call.<Collection<Permission>>getArgument(0)));

		return member;
	}

	private static Member member(long heldRole) {
		Role role = mock(Role.class);
		when(role.getIdLong()).thenReturn(heldRole);
		Member member = mock(Member.class);
		when(member.getRoles()).thenReturn(List.of(role));

		return member;
	}
}
