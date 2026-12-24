package me.whereareiam.yui.onboarding.journey.step;

import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.onboarding.service.OnboardingTestbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static me.whereareiam.yui.onboarding.service.OnboardingTestbed.MEMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ListedStepsTest {
	private static final String GROUPS = """
			- group: profile
			  earlier-members: ask-once
			  steps: [interests, languages]
			- group: accounts
			  when: [ { language: [ru, de] } ]
			  steps:
			    - links: { accounts: [ "identica:lantern" ] }
			""";

	@Test
	void theSteps_AreTakenInTheOrderTheyAreListed_BetweenTheFirstAndTheLast() {
		ListedSteps steps = testbed(GROUPS).getListed();

		List<String> order = Stream.of("end", "links", "unlisted", "languages", "welcome", "interests")
				.sorted((one, other) -> Integer.compare(steps.order(one), steps.order(other)))
				.toList();

		assertEquals(List.of("welcome", "interests", "languages", "links", "unlisted", "end"), order);
	}

	@Test
	void aStep_IsAskedOfWhomItsGroupIsFor() {
		OnboardingTestbed testbed = testbed(GROUPS);
		ListedSteps steps = testbed.getListed();

		assertTrue(steps.isAsked("interests", MEMBER).join());
		assertFalse(steps.isAsked("links", MEMBER).join());

		testbed.getFluctlights().put(Fluctlight.builder().user(testbed.getUser()).primaryLanguage(DiscordLocale.GERMAN).build());

		assertTrue(steps.isAsked("links", MEMBER).join());
	}

	@Test
	void aStepNobodyListed_IsNotAsked_AndTheFirstAndTheLastAlwaysAre() {
		ListedSteps steps = testbed("[]").getListed();

		assertFalse(steps.isAsked("languages", MEMBER).join());
		assertTrue(steps.isAsked(WelcomeStep.ID, MEMBER).join());
		assertTrue(steps.isAsked(EndStep.ID, MEMBER).join());
	}

	@Test
	void onlyTheGroupsThatSaySo_AreForEarlierMembers() {
		ListedSteps steps = testbed(GROUPS).getListed();

		assertTrue(steps.isForEarlierMembers("interests"));
		assertFalse(steps.isForEarlierMembers("links"));
		assertFalse(steps.isForEarlierMembers("unlisted"));
	}

	@Test
	void theSettingsOfAStep_AreReadAsItsPluginAsks() {
		ListedSteps steps = testbed(GROUPS).getListed();

		assertEquals(Optional.of(Map.of("accounts", List.of("identica:lantern"))), steps.settings("links", Map.class));
		assertEquals(Optional.empty(), steps.settings("interests", Map.class));

		IllegalArgumentException failure = assertThrows(IllegalArgumentException.class, () -> steps.settings("links", Integer.class));
		assertTrue(failure.getMessage().startsWith("settings.yml: steps.accounts: "), failure.getMessage());
	}

	@Test
	void mistakesInTheList_AreNamedByTheirGroup() {
		assertMistake("two groups have this name", "[ { group: a, steps: [x] }, { group: a, steps: [y] } ]");
		assertMistake("the step x is listed twice", "[ { group: b, steps: [x] }, { group: a, steps: [x] } ]");
		assertMistake("the step end is always asked and is not listed", "[ { group: a, steps: [end] } ]");
	}

	private static void assertMistake(String expected, String groups) {
		IllegalArgumentException failure = assertThrows(IllegalArgumentException.class, () -> testbed(groups));

		assertEquals("settings.yml: steps.a: " + expected, failure.getMessage());
	}

	private static OnboardingTestbed testbed(String steps) {
		return new OnboardingTestbed(OnboardingTestbed.listing(steps), mock(MessageChannel.class));
	}
}
