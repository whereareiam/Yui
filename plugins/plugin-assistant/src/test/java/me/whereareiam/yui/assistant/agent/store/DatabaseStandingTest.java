package me.whereareiam.yui.assistant.agent.store;

import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.assistant.entity.StandingEntity;
import me.whereareiam.yui.assistant.repository.StandingRepository;
import org.junit.jupiter.api.Test;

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

	private static final class InMemoryStanding extends InMemoryRepository<StandingEntity, String> implements StandingRepository {
		private InMemoryStanding() {
			super(StandingEntity::getId);
		}
	}
}
