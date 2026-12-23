package me.whereareiam.yui.assistant.agent.store;

import me.whereareiam.parley.feature.standing.model.Regard;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.assistant.entity.StandingEntity;
import me.whereareiam.yui.assistant.repository.StandingRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DatabaseStandingTest {
	@Test
	void eachAgent_KeepsItsOwnRegardForAMember() {
		InMemoryStanding repository = new InMemoryStanding();
		DatabaseStanding helper = new DatabaseStanding(repository, "helper");
		DatabaseStanding chatty = new DatabaseStanding(repository, "chatty");

		Regard regard = new Regard(-10, Instant.parse("2026-12-23T12:00:00Z"), Instant.parse("2026-12-20T12:00:00Z"));
		helper.save("42", regard);

		assertEquals(Optional.of(regard), helper.regard("42"));
		assertEquals(Optional.empty(), chatty.regard("42"));
	}

	private static final class InMemoryStanding extends InMemoryRepository<StandingEntity, String> implements StandingRepository {
		private InMemoryStanding() {
			super(StandingEntity::getId);
		}
	}
}
