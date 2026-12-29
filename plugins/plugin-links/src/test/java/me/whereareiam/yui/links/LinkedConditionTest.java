package me.whereareiam.yui.links;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.links.LinkedCondition;
import me.whereareiam.yui.links.LinksTestbed;
import me.whereareiam.yui.links.member.LinkedMembers;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static me.whereareiam.yui.links.LinksTestbed.FORUM;
import static me.whereareiam.yui.links.LinksTestbed.LANTERN;
import static me.whereareiam.yui.links.LinksTestbed.MEMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests {@code links:linked} as a server owner writes it.
 */
class LinkedConditionTest {
	private static final String LINKED = "[ { links:linked: identica:lantern } ]";
	private static final String NOT_LINKED = "[ { not: { links:linked: identica:lantern } } ]";
	private static final String EITHER = "[ { links:linked: [identica:lantern, forum:main] } ]";
	private static final Map<Long, Set<String>> ACCOUNT = Map.of(MEMBER, Set.of("a"));

	private final Guild guild = mock(Guild.class);
	private final Member member = mock(Member.class);
	private final Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
	private LinksTestbed links;

	@AfterEach
	void close() {
		links.close();
	}

	@Test
	void itHolds_ForWhoIsLinked_AndItsOppositeForTheRest() {
		start();
		links.links().replace(LANTERN, ACCOUNT);
		assertTrue(check(LINKED).passed());
		assertFalse(check(NOT_LINKED).passed());

		links.links().replace(LANTERN, Map.of());
		assertTrue(check(NOT_LINKED).passed());

		Verdict.Failed refused = assertInstanceOf(Verdict.Failed.class, check(LINKED));
		assertEquals("links:linked.not-linked", refused.key().orElseThrow());
	}

	@Test
	void oneOfSeveralTargets_IsEnough_AlsoWhileAnotherIsUnknown() {
		start();
		links.links().replace(FORUM, ACCOUNT);
		assertTrue(check(EITHER).passed());

		links.links().replace(FORUM, Map.of());
		assertInstanceOf(Verdict.Broken.class, check(EITHER));
	}

	@Test
	void whileNothingCanTell_NobodyPasses_EitherWay() {
		start();

		assertInstanceOf(Verdict.Broken.class, check(LINKED));
		assertInstanceOf(Verdict.Broken.class, check(NOT_LINKED));
	}

	@Test
	void whoLinked_IsWhatRolesAndChannelsAreMatchedBy() {
		start();

		assertEquals(Set.of(LANTERN, FORUM),
				links.bean(LinkedCondition.class).values(new LinkedCondition.Settings(List.of(LANTERN, FORUM))));
		assertEquals("links:" + links.bean(LinkedCondition.class).name(), links.bean(LinkedMembers.class).fact());
	}

	private void start() {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(MEMBER);
		when(member.getIdLong()).thenReturn(MEMBER);
		when(member.getUser()).thenReturn(user);
		when(member.getGuild()).thenReturn(guild);
		when(guild.getMembers()).thenReturn(List.of(member));
		when(guild.getMember(user)).thenReturn(member);
		links = new LinksTestbed(null, guild);
	}

	private Verdict check(String requires) {
		Conditions conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(), List.of());
		conditions.scope("links").register(links.bean(LinkedCondition.class));
		InMemoryFluctlightService people = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
		people.put(Fluctlight.builder().user(member.getUser()).primaryLanguage(DiscordLocale.ENGLISH_US).build());

		return new DefaultRequirementChecks(new FixedHomeGuild(guild), people)
				.check(conditions.deferredPlace("test.requires", read(requires), PermissionParts.ACTOR), member).join();
	}

	private Requirements read(String requires) {
		try {
			return configura.mapper().readValue(requires, Requirements.class);
		} catch (IOException malformed) {
			throw new UncheckedIOException(malformed);
		}
	}
}
