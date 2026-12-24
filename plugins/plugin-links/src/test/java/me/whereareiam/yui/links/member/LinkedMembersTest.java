package me.whereareiam.yui.links.member;

import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.links.LinksTestbed;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static me.whereareiam.yui.links.LinksTestbed.LANTERN;
import static me.whereareiam.yui.links.LinksTestbed.MEMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests who counts as linked, and who is announced.
 */
class LinkedMembersTest {
	private final Guild guild = mock(Guild.class);
	private final LinksTestbed links = new LinksTestbed(null, guild);

	@AfterEach
	void close() {
		links.close();
	}

	@Test
	void aMember_IsLinked_UntilTheLastAccountIsGone() {
		links.links().replace(LANTERN, Map.of());
		assertEquals(Optional.of(false), linked());

		links.links().linked(LANTERN, MEMBER, "a");
		links.links().linked(LANTERN, MEMBER, "b");
		links.links().unlinked(LANTERN, MEMBER, "a");
		assertEquals(Optional.of(true), linked());

		links.links().unlinked(LANTERN, MEMBER, "b");
		assertEquals(Optional.of(false), linked());
		assertEquals(4, changed().size());
	}

	@Test
	void nobodyCanTell_UntilAllLinksWereTold() {
		links.links().linked(LANTERN, MEMBER, "a");

		assertEquals(Optional.empty(), linked());
		assertEquals(List.of(), changed());
	}

	@Test
	void everyoneWhoseAnswerChanges_IsAnnounced_AllOfThemTheFirstTime() {
		Member linked = member(MEMBER);
		Member other = member(2);
		when(guild.getMembers()).thenReturn(List.of(linked, other));

		links.links().replace(LANTERN, Map.of(MEMBER, Set.of("a")));
		assertEquals(List.of(MEMBER, 2L), changed());

		links.links().replace(LANTERN, Map.of(MEMBER, Set.of("b"), 2L, Set.of("c")));
		assertEquals(List.of(MEMBER, 2L, 2L), changed());
	}

	private Optional<Boolean> linked() {
		return links.bean(LinkedMembers.class).find(LANTERN, MEMBER);
	}

	private List<Long> changed() {
		return links.getFacts().changes().stream().map(RecordingFacts.Changed::member).toList();
	}

	private static Member member(long id) {
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(id);

		return member;
	}
}
