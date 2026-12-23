package me.whereareiam.yui.assistant.chat;

import me.whereareiam.parley.Parley;
import me.whereareiam.parley.model.AgentSettings;
import me.whereareiam.parley.model.ParleySettings;
import me.whereareiam.parley.model.answer.Usage;
import me.whereareiam.parley.model.provider.HealthSettings;
import me.whereareiam.parley.testing.MemoryTranscript;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import me.whereareiam.yui.assistant.agent.AgentParts;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.common.limit.DefaultLimits;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.threeten.extra.MutableClock;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentLimitsTest {
	private MutableClock clock;
	private AgentLimits limits;
	private RunningAgent agent;

	@BeforeEach
	void setUp() {
		clock = MutableClock.of(Instant.parse("2026-12-12T12:00:00Z"), ZoneOffset.UTC);
		DefaultLimits core = new DefaultLimits(new StaticListableBeanFactory().getBeanProvider(LimitPersistence.class), clock);
		limits = new AgentLimits(core, clock);
		AgentEntry entry = new AgentEntry();
		entry.getLimits().setCooldown(Duration.ofSeconds(10));
		entry.getLimits().setPerMember(2);
		Parley parley = Parley.of(new ParleySettings(List.of(), List.of(), List.of(), HealthSettings.defaults()), List.of(), clock);
		AgentSettings settings = AgentSettings.builder().name("chatty").chain("c").instructions("").build();
		AgentParts parts = new AgentParts(parley, settings, new MemoryTranscript(), List.of());
		agent = new RunningAgent("chatty", entry, parts, null, null, ChatMessages.triggers(heard -> false), null, List.of());
	}

	@Test
	void aMember_WaitsOutTheCooldownBetweenAnswers() {
		limits.spend(agent, 1L, input(100), true);

		assertEquals(AgentLimits.Decision.HOLD, limits.check(agent, 1L));
		assertTrue(limits.cooldownUntil(agent, 1L).isPresent());
		assertEquals(AgentLimits.Decision.ANSWER, limits.check(agent, 2L));
		clock.add(java.time.Duration.ofSeconds(11));
		assertEquals(AgentLimits.Decision.ANSWER, limits.check(agent, 1L));
	}

	@Test
	void aMemberWhoseQuestionsTookTheDaysTokens_IsToldOnce() {
		agent.getEntry().getLimits().setTokensPerMember(1000);

		limits.spend(agent, 1L, input(600), false);
		assertEquals(AgentLimits.Decision.ANSWER, limits.check(agent, 1L));
		limits.spend(agent, 1L, input(600), false);

		assertEquals(AgentLimits.Decision.TELL, limits.check(agent, 1L));
		assertEquals(AgentLimits.Decision.ANSWER, limits.check(agent, 2L));
	}

	@Test
	void aMemberPastTheDaysAnswers_IsToldOnceAndAnsweredAgainTheNextDay() {
		limits.spend(agent, 1L, input(100), true);
		clock.add(java.time.Duration.ofMinutes(1));
		limits.spend(agent, 1L, input(100), true);
		clock.add(java.time.Duration.ofMinutes(1));

		assertEquals(AgentLimits.Decision.TELL, limits.check(agent, 1L));
		assertEquals(AgentLimits.Decision.WAIT, limits.check(agent, 1L));
		clock.add(java.time.Duration.ofDays(1));
		assertEquals(AgentLimits.Decision.ANSWER, limits.check(agent, 1L));
	}

	@Test
	void tokensReadFromTheCache_CountATenth() {
		agent.getEntry().getLimits().setTokensPerMember(1000);

		limits.spend(agent, 1L, Usage.builder().cacheRead(9_990).build(), false);
		assertEquals(AgentLimits.Decision.ANSWER, limits.check(agent, 1L));
		limits.spend(agent, 1L, Usage.builder().cacheRead(10).build(), false);

		assertEquals(AgentLimits.Decision.TELL, limits.check(agent, 1L));
	}

	@Test
	void tokensReadWrittenAndKeptInTheCache_CountInFull() {
		agent.getEntry().getLimits().setTokensPerMember(1000);

		limits.spend(agent, 1L, Usage.builder().input(400).cacheWritten(300).output(299).build(), false);
		assertEquals(AgentLimits.Decision.ANSWER, limits.check(agent, 1L));
		limits.spend(agent, 1L, input(1), false);

		assertEquals(AgentLimits.Decision.TELL, limits.check(agent, 1L));
	}

	@Test
	void theAgentsTokens_CountTheCacheTheSameWay() {
		agent.getEntry().getLimits().setTokensPerAgent(1000);

		limits.spend(agent, 1L, Usage.builder().cacheRead(9_990).build(), false);
		assertEquals(AgentLimits.Decision.ANSWER, limits.check(agent, 2L));
		limits.spend(agent, 1L, input(1), false);

		assertEquals(AgentLimits.Decision.TELL, limits.check(agent, 2L));
	}

	private static Usage input(int tokens) {
		return Usage.builder().input(tokens).build();
	}
}
