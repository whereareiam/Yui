---
title: Testing
description: Run a plugin's own classes in tests on Yui's fakes, its repositories in memory, and check its migrations.
---

A plugin's tests take Yui's fakes, which are published with its API. They stand in for Yui, so a test runs the plugin's own classes on them instead of standing in for its classes:

```kotlin
dependencies {
    testImplementation(testFixtures("me.whereareiam.yui:api:<yui version>"))
}
```

In Yui's own repository that is `testImplementation(testFixtures(projects.yuiApi))`. Assistant's `assistant-api` has fixtures of its own: `MappedToolArguments`, the arguments a model calls a tool with.

| Fake | Stands in for |
| --- | --- |
| `KeyTextService` | `TextService`: every text is its key and values |
| `PlainEmbeds` | `Embeds`: every embed starts empty, and one asked for by name is titled with its name |
| `RecordingReplies` | `Replies`: records each answer as `<kind> <key>` |
| `PlainLanguagePicker` | `LanguagePicker`: offers the languages it is given, each button labelled with its locale |
| `RecordingAuditService` | `AuditService`: records each entry as `<entry> <text>` |
| `InMemoryJourneyService`, `InMemoryConversationService`, `InMemoryFluctlightService` | journeys, conversations and members, kept in memory; a conversation opened `via` voice is an `InMemoryVoiceConversation`, with the options it opened with, its name, limit and access as code gave them, and who the test lets `join` and `leave` |
| `ManualScheduler` | `Scheduler`: runs timed jobs when the test calls `runDue()`, once its clock reached their time |
| `InMemoryDeadlines`, `InMemoryPrompts` | `Deadlines` and `Prompts`: keep what is set or asked, by key, and run nothing |
| `FixedHomeGuild` | `HomeGuild`: the guild the test gives, a mock, or none |
| `InMemoryPanelService` | `PanelService`: keeps panels by id and records redraws and replies, posting nothing |
| `RecordingActionService` | `ActionService`: binds every control at once and records its uses |
| `InMemoryRepository` | a plugin's Spring Data repository, its table in memory |

## Repositories

`InMemoryRepository` keeps rows by id and has the methods Spring Data's repositories have: `save`, `findById`, `existsById`, `findAll`, `count`, `deleteById` and `delete`. A test makes the plugin's repository of it by naming it and saying how an entity's id is made; a query of the repository's own is one filter:

```java
private static final class Picks extends InMemoryRepository<TopicPickEntity, TopicPickEntity.Key> implements TopicPickRepository {
	private Picks() {
		super(pick -> new TopicPickEntity.Key(pick.getUserId(), pick.getTopic()));
	}

	@Override
	public List<TopicPickEntity> findByUserId(Long userId) {
		return findAll(pick -> pick.getUserId().equals(userId));
	}
}
```

## Migrations

`MigrationLayout` holds a plugin's migrations to the rule of [Tables](../tables/index.md): each version written once in `common/`, and in the folders of the databases only the versions shipped there before, the same in each:

```java
class GreetingTest {
	@Test
	void migrations_AreWrittenOnce() {
		MigrationLayout.check("db/migration/greeting/", Set.of());
	}
}
```

A plugin that shipped versions in a copy per database names them, `Set.of("1", "2")`.
