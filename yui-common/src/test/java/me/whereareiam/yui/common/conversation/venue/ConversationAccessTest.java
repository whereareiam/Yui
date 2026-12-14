package me.whereareiam.yui.common.conversation.venue;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.common.config.ConfiguraConfiguration;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.type.member.RoleCondition;
import me.whereareiam.yui.common.permission.type.member.UserCondition;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The entries a channel or voice conversation is kept with: its people in one entry, each staff role in its own, then
 * the opening code's, and that Yui's own conditions bind and check them as Authority does.
 */
class ConversationAccessTest {
	private static final MappedAtlas ATLAS = MappedAtlas.empty().with("staff", DiscordKind.ROLE, 10L);
	private static final AccessEntry EVERYONE = new AccessEntry(AccessLevel.READ, Requirements.none(), null, null);

	private final Guild guild = mock(Guild.class);
	private final RequirementChecks checks = new DefaultRequirementChecks(new FixedHomeGuild(guild),
			new InMemoryFluctlightService(DiscordLocale.ENGLISH_US));

	@Test
	void entries_ThePeopleThenEachStaffRoleThenTheCodesOwn() {
		List<AccessEntry> entries = ConversationAccess.entries(Set.of(9L, 7L), List.of(RoleRef.of("staff"), RoleRef.of("12")),
				List.of(EVERYONE), AccessLevel.VOICE);

		assertEquals(4, entries.size());
		assertTrue(entries.subList(0, 3).stream().allMatch(entry -> entry.getLevel() == AccessLevel.VOICE));
		assertEquals(EVERYONE, entries.get(3));
	}

	@Test
	void entries_WithoutPeopleOrStaff_AreTheCodesOwn() {
		assertEquals(List.of(EVERYONE), ConversationAccess.entries(Set.of(), List.of(), List.of(EVERYONE), AccessLevel.WRITE));
	}

	@Test
	void entries_LetInThePeopleAndTheStaffAndNobodyElse() {
		List<AccessEntry> entries = ConversationAccess.entries(Set.of(7L, 9L), List.of(RoleRef.of("staff")), List.of(), AccessLevel.WRITE);
		Conditions conditions = new PermissionConfiguration().conditions(ConfiguraConfiguration.build(ConfigurationType.YAML, () -> ATLAS),
				Clock.systemUTC(), List.of(new UserCondition(ATLAS), new RoleCondition(ATLAS)));
		DeferredPlace people = conditions.deferredPlace("people", entries.get(0).getRequires(), PermissionParts.ACTOR);
		DeferredPlace staff = conditions.deferredPlace("staff", entries.get(1).getRequires(), PermissionParts.ACTOR);

		assertTrue(passes(people, member(9L, 0L)));
		assertFalse(passes(people, member(8L, 0L)));
		assertTrue(passes(staff, member(8L, 10L)));
		assertFalse(passes(staff, member(8L, 11L)));
	}

	// As Authority checks a member: through Yui's requirement checks, the member being in Yui's guild.
	private boolean passes(DeferredPlace place, Member member) {
		return checks.check(place, member).join().passed();
	}

	private Member member(long id, long heldRole) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(id);
		Role role = mock(Role.class);
		when(role.getIdLong()).thenReturn(heldRole);
		Member member = mock(Member.class);
		when(member.getUser()).thenReturn(user);
		when(member.getGuild()).thenReturn(guild);
		when(member.getRoles()).thenReturn(List.of(role));

		return member;
	}
}
