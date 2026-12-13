package me.whereareiam.yui.interests.service;

import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.fact.RecordingFacts.Changed;
import me.whereareiam.yui.interests.InterestsTestbed;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ItemPicksTest {
	private static final long MEMBER = InterestsTestbed.MEMBER;

	private final InterestsTestbed testbed = new InterestsTestbed();
	private final ItemPicks picks = testbed.getPicks();
	private final RecordingFacts facts = testbed.getFacts();

	@Test
	void picking_AnnouncesTheChangeAndHoldsTheItemsRoles() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();

		assertEquals(Set.of("development"), picks.active(MEMBER));
		assertEquals(List.of(new Changed(MEMBER, ItemPicks.FACT)), facts.changes());
		assertEquals(new FactRole(RoleRef.of("development"), true, "development"), picks.roles(MEMBER).getFirst());
		assertEquals(new FactRole(RoleRef.of("oraylen"), false, "oraylen"), picks.roles(MEMBER).get(1));
	}

	@Test
	void aGroup_IsShownWhenItsRequiresHolds() {
		assertEquals(List.of("reasons", "german"), picks.shownGroups(MEMBER).join());

		picks.pick(MEMBER, "reasons", List.of("development")).join();

		assertEquals(List.of("reasons", "software", "german"), picks.shownGroups(MEMBER).join());
	}

	@Test
	void picking_KeepsTheOtherGroupsPicksAndAtMostTheGroupsMaximum() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();

		picks.pick(MEMBER, "software", List.of("yui", "templify")).join();

		assertEquals(Set.of("development", "yui"), picks.active(MEMBER));
	}

	@Test
	void unpickingWhatAGroupFollowsFrom_KeepsItsPicksButTheyCountAsNotPicked() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();
		picks.pick(MEMBER, "software", List.of("yui")).join();

		picks.pick(MEMBER, "reasons", List.of("oraylen")).join();

		assertEquals(Set.of("oraylen"), picks.active(MEMBER));
		assertEquals(Set.of("oraylen", "yui"), picks.picked(MEMBER));
		assertEquals(new FactRole(RoleRef.of("yui"), false, "yui"), picks.roles(MEMBER).get(2));
	}

	@Test
	void anotherFactChanging_HidesTheGroupThatFollowsFromIt() {
		picks.pick(MEMBER, "german", List.of("stammtisch")).join();
		testbed.speaks(DiscordLocale.ENGLISH_US);

		picks.refresh(MEMBER).join();

		assertEquals(Set.of(), picks.active(MEMBER));
		assertEquals(List.of(new Changed(MEMBER, ItemPicks.FACT), new Changed(MEMBER, ItemPicks.FACT)), facts.changes());
	}

	@Test
	void aGroupShownAgain_CountsItsPicksAgain() {
		picks.pick(MEMBER, "german", List.of("stammtisch")).join();
		testbed.speaks(DiscordLocale.ENGLISH_US);
		picks.refresh(MEMBER).join();
		testbed.speaks(DiscordLocale.GERMAN);

		picks.refresh(MEMBER).join();

		assertEquals(Set.of("stammtisch"), picks.active(MEMBER));
	}

	@Test
	void pickingTheSameItems_AnnouncesNoChange() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();

		picks.pick(MEMBER, "reasons", List.of("development")).join();

		assertEquals(List.of(new Changed(MEMBER, ItemPicks.FACT)), facts.changes());
	}

	@Test
	void forgetting_DropsThePicksAndTheirRoles() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();

		picks.forget(MEMBER);

		assertEquals(Set.of(), picks.picked(MEMBER));
		assertEquals(new FactRole(RoleRef.of("development"), false, "development"), picks.roles(MEMBER).getFirst());
	}
}
