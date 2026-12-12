package me.whereareiam.yui.common.journey.position;

import me.whereareiam.yui.api.event.journey.session.JourneySessionRemovedEvent;
import me.whereareiam.yui.api.event.journey.step.JourneyStepEnteredEvent;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import me.whereareiam.yui.api.model.journey.session.JourneySessionRequest;
import me.whereareiam.yui.api.persistence.core.JourneyPositionPersistence;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.threeten.extra.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Where a journey stands: kept from its first step on, moved by its steps, timed by its member's answers, kept in the
 * database, and gone when it ends; a resumed journey keeps its first times.
 */
class JourneyPositionsTest {
	private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");

	private final MutableClock clock = MutableClock.of(NOON, ZoneOffset.UTC);
	private final Kept kept = new Kept();
	private final JourneyPositions positions = new JourneyPositions(provider(kept), clock);

	@Test
	void aJourneyIsKeptWhereItsStepIsAndTimedByTheLastAnswer() {
		JourneySessionRequest<Object> request = request();
		positions.begin(request);
		JourneySession<Object> session = JourneySession.start("one", request, "in-memory");

		positions.onStepEntered(new JourneyStepEnteredEvent(session, "welcome"));
		clock.add(Duration.ofMinutes(5));
		positions.answered(session);
		positions.onStepEntered(new JourneyStepEnteredEvent(session, "languages"));

		JourneyPosition expected = new JourneyPosition("onboarding", 7L, "languages", NOON, NOON.plus(Duration.ofMinutes(5)));
		assertEquals(Optional.of(expected), positions.get("onboarding", 7L));
		assertEquals(List.of(expected), kept.saved.subList(kept.saved.size() - 1, kept.saved.size()));
	}

	@Test
	void aResumedJourneyKeepsWhenItBeganAndWasLastAnswered() {
		JourneyPosition stood = new JourneyPosition("onboarding", 7L, "languages", NOON.minusSeconds(600), NOON.minusSeconds(60));
		JourneySessionRequest<Object> request = request().resumedFrom(stood);
		positions.begin(request);

		positions.onStepEntered(new JourneyStepEnteredEvent(JourneySession.start("two", request, "in-memory"), "languages"));

		assertEquals(Optional.of(stood), positions.get("onboarding", 7L));
	}

	@Test
	void anEndedJourneyLosesItsPosition() {
		JourneySessionRequest<Object> request = request();
		positions.begin(request);
		JourneySession<Object> session = JourneySession.start("three", request, "in-memory");
		positions.onStepEntered(new JourneyStepEnteredEvent(session, "welcome"));

		positions.onRemoved(new JourneySessionRemovedEvent(session));

		assertEquals(Optional.empty(), positions.get("onboarding", 7L));
		assertEquals(List.of("onboarding:7"), kept.removed);
	}

	@Test
	void loadReadsThePositionsKeptByAnEarlierRun() {
		kept.stored.add(new JourneyPosition("onboarding", 8L, "end", NOON, NOON));

		positions.load();

		assertEquals(List.of(new JourneyPosition("onboarding", 8L, "end", NOON, NOON)), List.copyOf(positions.of("onboarding")));
	}

	private static JourneySessionRequest<Object> request() {
		return JourneySessionRequest.builder("onboarding", 7L, Object.class, new Object()).build();
	}

	@SuppressWarnings("unchecked")
	private static ObjectProvider<JourneyPositionPersistence> provider(JourneyPositionPersistence persistence) {
		ObjectProvider<JourneyPositionPersistence> provider = mock(ObjectProvider.class);
		when(provider.getIfAvailable()).thenReturn(persistence);

		return provider;
	}

	// The database, as lists.
	private static final class Kept implements JourneyPositionPersistence {
		private final List<JourneyPosition> saved = new ArrayList<>();
		private final List<String> removed = new ArrayList<>();
		private final List<JourneyPosition> stored = new ArrayList<>();

		@Override
		public void save(JourneyPosition position) {
			saved.add(position);
		}

		@Override
		public void remove(String journeyId, long participantId) {
			removed.add(journeyId + ':' + participantId);
		}

		@Override
		public List<JourneyPosition> all() {
			return stored;
		}
	}
}
