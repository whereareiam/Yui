package me.whereareiam.yui.assistant.agent.store;

import me.whereareiam.yui.assistant.entity.StandingEntity;
import me.whereareiam.yui.assistant.repository.StandingRepository;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseStandingTest {
	@Test
	void eachAgent_KeepsItsOwnPointsForAMember() {
		InMemoryStanding repository = new InMemoryStanding();
		DatabaseStanding helper = new DatabaseStanding(repository, "helper");
		DatabaseStanding chatty = new DatabaseStanding(repository, "chatty");

		helper.save("42", -10);

		assertEquals(-10, helper.points("42"));
		assertEquals(0, chatty.points("42"));
	}

	private static final class InMemoryStanding implements StandingRepository {
		private final Map<String, StandingEntity> rows = new HashMap<>();

		@Override
		public Optional<StandingEntity> findById(String id) {
			return Optional.ofNullable(rows.get(id));
		}

		@Override
		public StandingEntity save(StandingEntity standing) {
			rows.put(standing.getId(), standing);

			return standing;
		}
	}
}
