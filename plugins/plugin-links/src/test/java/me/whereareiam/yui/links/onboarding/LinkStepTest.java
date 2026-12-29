package me.whereareiam.yui.links.onboarding;

import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneySignal;
import me.whereareiam.yui.api.journey.model.JourneyStepContext;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.journey.session.model.JourneySessionRequest;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.plugin.optional.PluginScan;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.links.FakeSource;
import me.whereareiam.yui.links.LinksTestbed;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongPredicate;

import static me.whereareiam.yui.links.LinksTestbed.FORUM;
import static me.whereareiam.yui.links.LinksTestbed.LANTERN;
import static me.whereareiam.yui.links.LinksTestbed.MEMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests the step of onboarding that asks for accounts, and whom it asks.
 */
class LinkStepTest {
	private static final String ONE = "accounts: [identica:lantern]";
	private static final String REQUIRED = "{ accounts: [identica:lantern], required: true }";
	private static final Map<Long, Set<String>> LINKED = Map.of(MEMBER, Set.of("a"));

	private LinksTestbed links;
	private FakeSource identica;
	private JourneyStepContext<Object> context;

	@AfterEach
	void close() {
		if (links != null) links.close();
	}

	@Test
	void withoutAccounts_NobodyIsAsked() {
		start("{}");

		assertEquals("SKIP", policy());
	}

	@Test
	void aMemberKnownToBeLinked_SkipsTheStep() {
		start(ONE);
		links.links().replace(LANTERN, LINKED);

		assertEquals("SKIP", policy());
	}

	@Test
	void aTargetNoRunningPluginLinks_IsNotAskedFor() {
		start(ONE);
		links.stop("identica");

		assertEquals("SKIP", policy());
	}

	@Test
	void aNewLink_MovesTheMemberOn() {
		start(ONE);
		links.links().replace(LANTERN, Map.of());
		assertEquals("ALLOW", policy());
		assertWaits(step().onEnter(context));
		assertEquals("Link lantern", shown().getEmbeds().getFirst().getTitle());
		assertEquals(List.of("Link account", "Not now"), labels());

		assertEquals(List.of(), links.getJourneys().signals());
		links.links().linked(LANTERN, MEMBER, "a");

		assertGoesOn(answerLast());
	}

	@Test
	void notNow_GoesOnWithoutAnAccount_OnceForTwoClicks() {
		start(ONE);
		step().onEnter(context);

		answers().onLater(click());
		JourneySignal first = links.getJourneys().signals().getLast();
		assertGoesOn(step().onSignal(context, first));
		assertWaits(step().onSignal(context, first));

		answers().onLater(click());
		assertEquals(1, links.getJourneys().signals().size());
	}

	@Test
	void aRequiredAccount_LeavesNoWayOnButLinkingIt() {
		start(REQUIRED);
		assertWaits(step().onEnter(context));
		assertEquals(List.of("Link account"), labels());

		links.links().linked(LANTERN, MEMBER, "a");

		assertGoesOn(answerLast());
	}

	@Test
	void notNow_OfAMessageFromBefore_AsksARequiredAccountAgain() {
		start(REQUIRED);
		step().onEnter(context);

		answers().onLater(click());

		assertWaits(answerLast());
		assertEquals(2, links.getOnboarding().shown().size());
		assertEquals(List.of("Link account"), labels());
	}

	@Test
	void linkAccount_IsTheSourcesToAnswer() {
		start(ONE);
		step().onEnter(context);

		answers().onLink(click());

		assertEquals(List.of("lantern"), identica.begun());
		assertEquals(List.of(), links.getJourneys().signals());
	}

	@Test
	void aPage_IsOpenedByTheButtonItself_WithCheckAndNotNow() {
		start(ONE);
		identica.opens("https://example.com/link");
		assertWaits(step().onEnter(context));

		Button link = shown().getComponentTree().findAll(Button.class).getFirst();
		assertEquals("https://example.com/link", link.getUrl());
		assertEquals(List.of("Link account", "Check", "Not now"), labels());

		identica.knows(MEMBER);
		answers().onCheck(clickButton(1));
		assertGoesOn(answerLast());
	}

	@Test
	void check_WhenNotLinkedYet_StaysOnStep() {
		start(REQUIRED);
		identica.opens("https://example.com/link");
		assertWaits(step().onEnter(context));
		assertEquals(List.of("Link account", "Check"), labels());

		answers().onCheck(clickButton(1));
		assertEquals(List.of(), links.getJourneys().signals());
	}

	@Test
	void linkAccount_GoesOn_WhenThePluginStoppedMeanwhile() {
		start("accounts: [forum:main, identica:lantern, identica:harbour]");
		links.start("forum", "main");
		step().onEnter(context);
		answers().onLater(click());
		answerLast();
		assertEquals("Link lantern", shown().getEmbeds().getFirst().getTitle());

		links.stop("identica");
		answers().onLink(click());

		// Not back to the forum, which the member declined.
		assertGoesOn(answerLast());
	}

	@Test
	void theButtons_AreTheMembersAlone() {
		start(ONE);
		step().onEnter(context);

		ComponentAttributes bound = links.bean(InteractionService.class).getAttributes(click());
		assertTrue(bound.check().isPresent());
		assertEquals("session-1", bound.get(JourneyKeys.SESSION_ID).orElseThrow());
	}

	@Test
	void aSourceThatIsAway_StillShowsTheStep_WhichGoesOnOnceItSaysTheMemberIsLinked() {
		start(ONE);
		assertEquals("ALLOW", policy());
		assertWaits(step().onEnter(context));

		links.links().replace(LANTERN, LINKED);

		assertGoesOn(answerLast());
	}

	@Test
	void aLinkYuiForgot_IsAskedOfTheSource() {
		start(ONE);
		links.links().replace(LANTERN, Map.of());
		identica.knows(MEMBER);

		step().onEnter(context);

		assertGoesOn(answerLast());
	}

	@Test
	void severalTargets_AreAskedOneAfterTheOther_AcrossPlugins() {
		start("accounts: [identica:harbour, identica:gone, forum:main]");
		links.start("forum", "main");
		step().onEnter(context);
		assertEquals("harbour", shown().getEmbeds().getFirst().getFooter().getText());

		answers().onLater(click());
		assertWaits(answerLast());
		assertEquals("main", shown().getEmbeds().getFirst().getFooter().getText());

		answers().onLater(click());
		assertGoesOn(answerLast());
	}

	@Test
	void theStep_IsOfferedToEarlierMembers_WhenAllLinksWereTold() {
		start("accounts: [identica:lantern, forum:main]");
		links.links().replace(LANTERN, LINKED);
		assertEquals(Set.of(), links.getOnboarding().offered().keySet());

		links.start("forum", "main");
		links.links().replace(FORUM, LINKED);
		LongPredicate wanted = links.getOnboarding().offered().get(LinkStep.ID);
		assertFalse(wanted.test(MEMBER));
		assertTrue(wanted.test(2));
	}

	@Test
	void accountsNoPluginLinks_AreFound() {
		start("accounts: [identica:gone, forum:main]");
		assertEquals(List.of("identica:gone", "forum:main"), links.bean(TargetCheck.class).unknown());

		links.start("forum", "main");
		assertEquals(List.of("identica:gone"), links.bean(TargetCheck.class).unknown());
	}

	@Test
	void theStep_IsThereOnlyWhileOnboardingRuns_AndNothingOfItIsLoadedWithoutIt() {
		String plugin = "me.whereareiam.yui.links";
		PluginScan without = PluginScan.of(plugin, "links", Set.of("onboarding"), Set.of());
		PluginScan with = PluginScan.of(plugin, "links", Set.of("onboarding"), Set.of("onboarding"));

		assertTrue(without.loaded().stream().noneMatch(name -> name.startsWith(plugin + ".onboarding.")), without.loaded().toString());
		assertTrue(with.beans().contains(LinkStep.class.getName()));
	}

	private void start(String step) {
		links = new LinksTestbed(step, null);
		identica = links.start("identica", "lantern", "harbour");
		JourneySession<Object> session = links.getJourneys()
				.start(JourneySessionRequest.builder("onboarding", MEMBER, Object.class, new Object()).build());
		context = new JourneyStepContext<>(session, null);
	}

	private String policy() {
		return step().evaluatePolicy(context).getType().name();
	}

	private JourneyInstruction answerLast() {
		return step().onSignal(context, links.getJourneys().signals().getLast());
	}

	private MessageEditData shown() {
		return links.getOnboarding().shown().getLast();
	}

	private List<String> labels() {
		return shown().getComponentTree().findAll(Button.class).stream().map(Button::getLabel).toList();
	}

	private ButtonInteractionEvent click() {
		return clickButton(0);
	}

	private ButtonInteractionEvent clickButton(int index) {
		String id = shown().getComponentTree().findAll(Button.class).get(index).getCustomId();
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(MEMBER);
		ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, Answers.RETURNS_DEEP_STUBS);
		doReturn(user).when(event).getUser();
		when(event.getComponentId()).thenReturn(id);

		return event;
	}

	private LinkStepAnswers answers() {
		return links.bean(LinkStepAnswers.class);
	}

	private LinkStep step() {
		return links.bean(LinkStep.class);
	}

	private static void assertWaits(JourneyInstruction instruction) {
		assertEquals(JourneyInstruction.waitForSignal().getType(), instruction.getType());
	}

	private static void assertGoesOn(JourneyInstruction instruction) {
		assertEquals(JourneyInstruction.next().getType(), instruction.getType());
	}
}
