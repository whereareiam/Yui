package me.whereareiam.yui.assistant.chat;

import me.whereareiam.parley.common.Parley;
import me.whereareiam.parley.model.AgentSettings;
import me.whereareiam.parley.model.ParleySettings;
import me.whereareiam.parley.model.provider.HealthSettings;
import me.whereareiam.parley.testing.MemoryTranscript;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.assistant.agent.AgentParts;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.threeten.extra.MutableClock;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LimitsTest {
	private MutableClock clock;
	private Limits limits;
	private RunningAgent agent;

	@BeforeEach
	void setUp() {
		clock = MutableClock.of(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);
		limits = new Limits(clock);
		AgentEntry entry = new AgentEntry();
		entry.getLimits().setCooldown(Duration.ofSeconds(10));
		entry.getLimits().setPerMember(2);
		Parley parley = Parley.of(new ParleySettings(List.of(), List.of(), HealthSettings.defaults()), List.of(), clock);
		AgentSettings settings = AgentSettings.builder().name("chatty").chain("c").instructions("").build();
		AgentParts parts = new AgentParts(parley, settings, new MemoryTranscript(), List.of());
		agent = new RunningAgent("chatty", entry, parts, null, null, List.of());
	}

	@Test
	void aMember_WaitsOutTheCooldownBetweenAnswers() {
		limits.spend(agent, "1", 100, true);

		assertEquals(Limits.Decision.WAIT, limits.check(agent, "1"));
		assertEquals(Limits.Decision.ANSWER, limits.check(agent, "2"));
		clock.add(java.time.Duration.ofSeconds(11));
		assertEquals(Limits.Decision.ANSWER, limits.check(agent, "1"));
	}

	@Test
	void aMemberWhoseQuestionsTookTheDaysTokens_IsToldOnce() {
		agent.getEntry().getLimits().setTokensPerMember(1000);

		limits.spend(agent, "1", 600, false);
		assertEquals(Limits.Decision.ANSWER, limits.check(agent, "1"));
		limits.spend(agent, "1", 600, false);

		assertEquals(Limits.Decision.TELL, limits.check(agent, "1"));
		assertEquals(Limits.Decision.ANSWER, limits.check(agent, "2"));
	}

	@Test
	void aMemberPastTheDaysAnswers_IsToldOnceAndAnsweredAgainTheNextDay() {
		limits.spend(agent, "1", 100, true);
		clock.add(java.time.Duration.ofMinutes(1));
		limits.spend(agent, "1", 100, true);
		clock.add(java.time.Duration.ofMinutes(1));

		assertEquals(Limits.Decision.TELL, limits.check(agent, "1"));
		assertEquals(Limits.Decision.WAIT, limits.check(agent, "1"));
		clock.add(java.time.Duration.ofDays(1));
		assertEquals(Limits.Decision.ANSWER, limits.check(agent, "1"));
	}
}
