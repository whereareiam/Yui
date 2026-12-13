package me.whereareiam.yui.interests.command;

import me.whereareiam.yui.api.fact.RecordingFacts.Changed;
import me.whereareiam.yui.api.message.NoTexts;
import me.whereareiam.yui.api.plugin.optional.PluginScan;
import me.whereareiam.yui.assistant.api.exception.ToolMistakeException;
import me.whereareiam.yui.assistant.api.model.MappedToolArguments;
import me.whereareiam.yui.assistant.api.model.ToolCall;
import me.whereareiam.yui.assistant.api.model.ToolContext;
import me.whereareiam.yui.interests.InterestsTestbed;
import me.whereareiam.yui.interests.service.GroupNames;
import me.whereareiam.yui.interests.service.ItemPicks;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PickToolTest {
	private static final long MEMBER = InterestsTestbed.MEMBER;

	private final InterestsTestbed testbed = new InterestsTestbed();
	private final ItemPicks picks = testbed.getPicks();
	private final PickTool tool = new PickTool(testbed.getGroups(), picks, new GroupNames(new NoTexts()), testbed.getFluctlights());

	@Test
	void picking_ChangesTheAuthorsPicksAsTheirOwnPickWould() {
		String result = run(Map.of("group", "reasons", "add", List.of("development", "oraylen"), "remove", List.of()));

		assertEquals(Set.of("development", "oraylen"), picks.active(MEMBER));
		assertEquals(List.of(new Changed(MEMBER, ItemPicks.FACT)), testbed.getFacts().changes());
		assertTrue(result.startsWith("Changed reasons: added development (development), oraylen (oraylen); removed nothing."), result);
	}

	@Test
	void theMember_IsTheMessagesAuthorWhateverTheModelPasses() {
		run(Map.of("group", "reasons", "add", List.of("oraylen"), "remove", List.of(), "member", "7"));

		assertEquals(Set.of("oraylen"), picks.active(MEMBER));
		assertEquals(Set.of(), picks.picked(7L));
		assertEquals(List.of("group", "add", "remove"), tool.parameters().stream().map(parameter -> parameter.getName()).toList());
	}

	@Test
	void removing_UnpicksAndKeepsTheRest() {
		picks.pick(MEMBER, "reasons", List.of("development", "oraylen")).join();

		run(Map.of("group", "reasons", "add", List.of(), "remove", List.of("oraylen")));

		assertEquals(Set.of("development"), picks.active(MEMBER));
	}

	@Test
	void fewerThanTheGroupsMin_IsRefused() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();
		picks.pick(MEMBER, "software", List.of("yui")).join();

		String result = run(Map.of("group", "software", "add", List.of(), "remove", List.of("yui")));

		assertEquals("Nothing changed: software needs at least 1 picked, and this leaves 0.", result);
		assertEquals(Set.of("development", "yui"), picks.active(MEMBER));
	}

	@Test
	void moreThanTheGroupsMost_IsRefused() {
		picks.pick(MEMBER, "reasons", List.of("development")).join();
		picks.pick(MEMBER, "software", List.of("yui")).join();

		String result = run(Map.of("group", "software", "add", List.of("templify"), "remove", List.of()));

		assertEquals("Nothing changed: software allows at most 1 picked, and this makes 2.", result);
		assertEquals(Set.of("development", "yui"), picks.active(MEMBER));
	}

	@Test
	void aGroupNotShownToTheMember_IsRefusedLikeAnUnknownOne() {
		ToolMistakeException hidden = assertThrows(ToolMistakeException.class,
				() -> run(Map.of("group", "software", "add", List.of("yui"), "remove", List.of())));
		ToolMistakeException unknown = assertThrows(ToolMistakeException.class,
				() -> run(Map.of("group", "games", "add", List.of("chess"), "remove", List.of())));

		assertEquals("The member has no group software; theirs are reasons (development, oraylen), german (stammtisch).",
				hidden.getMessage());
		assertTrue(unknown.getMessage().startsWith("The member has no group games;"), unknown.getMessage());
		assertEquals(Set.of(), picks.picked(MEMBER));
	}

	@Test
	void anItemTheGroupDoesNotOffer_IsAMistake() {
		ToolMistakeException mistake = assertThrows(ToolMistakeException.class,
				() -> run(Map.of("group", "reasons", "add", List.of("stammtisch"), "remove", List.of())));

		assertEquals("The group reasons has no item stammtisch; its items are development, oraylen.", mistake.getMessage());
		assertEquals(Set.of(), picks.picked(MEMBER));
	}

	@Test
	void picksAlreadySo_ChangeNothing() {
		picks.pick(MEMBER, "reasons", List.of("oraylen")).join();

		String result = run(Map.of("group", "reasons", "add", List.of("oraylen"), "remove", List.of("development")));

		assertEquals("Nothing changed: the member's picks were already so.", result);
		assertEquals(List.of(new Changed(MEMBER, ItemPicks.FACT)), testbed.getFacts().changes());
	}

	@Test
	void theTool_IsOfferedOnlyWhileAssistantRuns_AndNotLoadedWithoutIt() {
		PluginScan without = PluginScan.of("me.whereareiam.yui.interests.command", "interests", Set.of("assistant"), Set.of());
		PluginScan with = PluginScan.of("me.whereareiam.yui.interests.command", "interests", Set.of("assistant"), Set.of("assistant"));

		assertFalse(without.beans().contains(PickTool.class.getName()));
		assertFalse(without.loaded().contains(PickTool.class.getName()));
		assertTrue(with.beans().contains(PickTool.class.getName()));
	}

	private String run(Map<String, ?> arguments) {
		Member author = mock(Member.class);
		when(author.getIdLong()).thenReturn(MEMBER);
		when(author.getUser()).thenReturn(testbed.getUser());

		return tool.run(new ToolCall(new ToolContext("helper", mock(Message.class), author), new MappedToolArguments(arguments)));
	}
}
