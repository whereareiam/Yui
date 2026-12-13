package me.whereareiam.yui.adapter.database.adapter.deadline;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.adapter.database.TestDatabases;
import me.whereareiam.yui.api.deadline.prompt.Answerers;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.persistence.core.deadline.PromptPersistence;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link PromptPersistenceAdapter} on a real database, once on each database Yui supports: H2 in memory, and
 * PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class PromptPersistenceAdapterIntegrationTest {
	@Nested
	class OnH2 extends Checks {
		@DynamicPropertySource
		static void database(DynamicPropertyRegistry registry) {
			TestDatabases.h2(registry);
		}
	}

	@Nested
	@Testcontainers(disabledWithoutDocker = true)
	class OnPostgresql extends Checks {
		@DynamicPropertySource
		static void database(DynamicPropertyRegistry registry) {
			TestDatabases.postgresql(registry);
		}
	}

	@Nested
	@Testcontainers(disabledWithoutDocker = true)
	class OnMariadb extends Checks {
		@DynamicPropertySource
		static void database(DynamicPropertyRegistry registry) {
			TestDatabases.mariadb(registry);
		}
	}

	/**
	 * The tests themselves, which each database above runs.
	 */
	@Transactional
	@SpringBootTest(classes = TestDatabaseConfiguration.class)
	abstract static class Checks {
		private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");

		@PersistenceContext
		private EntityManager entityManager;

		@Autowired
		private PromptPersistenceAdapter adapter;

		@Test
		void save_APromptWithItsQuestionAndReminders_ReadsBackAsItWas() {
			Prompt prompt = Prompt.builder()
					.key("conversation.idle:1")
					.channel(1L)
					.subject("1")
					.dueAt(NOON.plusSeconds(900))
					.defaultAction("conversation.idle")
					.question(new Prompt.Question("Closing", "In 30 seconds",
							List.of(Prompt.Answer.button("Keep open", "conversation.keep-open")), Answerers.check("conversation.members"),
							NOON.plusSeconds(870)))
					.reminder(new Prompt.Reminder(NOON.plusSeconds(300), "Still there?", "First"))
					.reminder(new Prompt.Reminder(NOON.plusSeconds(600), "Still there?", "Second"))
					.build();
			adapter.save(new PromptPersistence.Stored(prompt, true, 7L, 1));
			reread();

			assertEquals(List.of(new PromptPersistence.Stored(prompt, true, 7L, 1)), adapter.all());
		}

		@Test
		void save_AQuestionWithButtonValuesAndMenus_ReadsBackItsAnswersInOrder() {
			List<Prompt.Answer> answers = List.of(
					Prompt.Answer.button("Keep it", "rooms:keep"),
					Prompt.Answer.menu("Pass it to…", "rooms:pass-to",
							List.of(Prompt.Answer.option("Tomo", "789"), Prompt.Answer.option("Ren", "790"))),
					Prompt.Answer.button("Close it", "rooms:close", "now"),
					Prompt.Answer.menu("Or wait…", "rooms:wait", List.of(Prompt.Answer.option("A minute", "1m"))));
			Prompt prompt = Prompt.builder()
					.key("rooms:leaving.5")
					.channel(5L)
					.subject("5")
					.dueAt(NOON)
					.question(new Prompt.Question("Left", "What now?", answers, Answerers.check("rooms:owner"), null))
					.build();
			adapter.save(new PromptPersistence.Stored(prompt, true, 9L, 0));
			reread();

			assertEquals(List.of(new PromptPersistence.Stored(prompt, true, 9L, 0)), adapter.all());
		}

		@Test
		void save_AQuestionForAFixedSetOrAnyone_ReadsBackWhoMayAnswer() {
			Prompt members = question("tickets:close.3", Answerers.members(List.of(7L, 8L)));
			Prompt anyone = question("tickets:close.4", Answerers.anyone());
			adapter.save(new PromptPersistence.Stored(members, false, null, 0));
			adapter.save(new PromptPersistence.Stored(anyone, false, null, 0));
			reread();

			List<PromptPersistence.Stored> expected = List.of(new PromptPersistence.Stored(members, false, null, 0),
					new PromptPersistence.Stored(anyone, false, null, 0));
			assertEquals(expected, adapter.all().stream().sorted(Comparator.comparing(stored -> stored.getPrompt().getKey())).toList());
		}

		@Test
		void save_APromptOfTheSameKey_ReplacesItAndRemoveTakesIt() {
			Prompt first = Prompt.builder().key("onboarding:follow-up.2").channel(2L).subject("2").dueAt(NOON).build();
			Prompt second = first.toBuilder().dueAt(NOON.plusSeconds(60)).defaultAction("onboarding:expire").build();
			adapter.save(new PromptPersistence.Stored(first, true, null, 0));
			adapter.save(new PromptPersistence.Stored(second, true, null, 0));
			reread();

			assertEquals(List.of(new PromptPersistence.Stored(second, true, null, 0)), adapter.all());

			adapter.remove("onboarding:follow-up.2");
			reread();
			assertEquals(List.of(), adapter.all());
		}

		private static Prompt question(String key, Answerers answerers) {
			return Prompt.builder()
					.key(key)
					.channel(3L)
					.subject("3")
					.dueAt(NOON)
					.question(new Prompt.Question("Close?", "Close the ticket",
							List.of(Prompt.Answer.button("Yes, close", "tickets:close")),
							answerers, null))
					.build();
		}

		// Writes what is pending and forgets loaded entities, so the next search reads the table.
		private void reread() {
			entityManager.flush();
			entityManager.clear();
		}
	}
}
