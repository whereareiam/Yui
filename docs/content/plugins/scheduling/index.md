---
title: Scheduling
description: Run work later or every period, and keep deadlines and questions that outlive a restart.
---

Yui has one place for work that runs later: its `Scheduler` for work in memory, `Deadlines` for a time that must outlive a restart, and `Prompts` for a question in a channel that answers itself when nobody does. A plugin starts no threads or executors of its own.

## Scheduler

Inject `Scheduler`. Your plugin gets one of its own: every job it scheduled is cancelled when the plugin stops, so a job never outlives its code.

```java
@Component
@RequiredArgsConstructor
public class RoomSweep {
	private final Scheduler scheduler;

	@PostConstruct
	void schedule() {
		scheduler.every("sweep empty rooms", Duration.ofMinutes(5), this::sweep);
	}
}
```

| | |
| --- | --- |
| `run(name, work)` | runs it as soon as it can |
| `submit(name, supplier)` | the same, with a `CompletableFuture` of what it returns, or of its failure |
| `at(name, instant, work)` | once at an instant, read against Yui's `Clock`; one that passed runs at once |
| `after(name, delay, work)` | once after a delay |
| `every(name, period, work)` | every period, the first time after one period; `every(name, first, period, work)` sets the first |
| `serial(name)` | a lane: what runs on it runs one piece at a time, in the order it was asked for |

`at`, `after` and `every` give a `ScheduledJob` to `cancel()`. The period of `every` counts from the end of a run, so runs of one job never overlap. A job that throws is logged with its name, and the job still runs at its next time. Work that must not overlap, such as changes to the same channels, goes to one `serial` lane.

Read the time from the `Clock` bean rather than `Instant.now()`, so tests can move it. Tests of Yui's own plugins use `ManualScheduler` from the API's test fixtures: it runs timed jobs when the test calls `runDue()`, once the clock it was given reached their time.

## Deadlines

A deadline is kept in Yui's database: it outlives a restart, and one that passed while Yui was away runs once Yui has started. So it never holds code, only ids: a key, unique among all deadlines, the id of the action that runs when it passes, and a subject the action is about.

```java
deadlines.set(new Deadline("idle." + roomId, "close-idle", Long.toString(roomId), clock.instant().plus(idle)));
deadlines.touch("idle." + roomId, clock.instant().plus(idle));   // pushed back after activity
deadlines.cancel("idle." + roomId);
```

The action is a bean, found by its id:

```java
@Component
@RequiredArgsConstructor
public class CloseIdleRoom implements DeadlineAction {
	private final Rooms rooms;

	public String getId() {
		return "close-idle";
	}

	public void run(Deadline deadline) {
		rooms.close(Long.parseLong(deadline.getSubject()));
	}
}
```

`DeadlineAction.of("close-idle", deadline -> rooms.close(...))` makes one from a `@Bean` method. An id is made of lower-case letters, digits, `.` and `-`. Your plugin's keys and action ids are qualified with its id (`rooms:close-idle`), so plugins cannot take each other's. While your plugin is stopped, its deadlines that pass wait, and run once it is back.

## Prompts

A prompt asks a question in a channel, on a deadline: its answers are buttons under it, each running an action, and when nobody answers in time, its default action runs. Reminders may come before. It is how a conversation warns before it closes, with **Keep open**.

```java
prompts.ask(Prompt.builder()
		.key("idle." + roomId)
		.channel(roomId)
		.subject(Long.toString(roomId))
		.dueAt(closes)
		.defaultAction("close-idle")
		.question(new Prompt.Question(title, description, List.of(new Prompt.Answer(keepLabel, "keep-open")),
				closes.minus(Duration.ofMinutes(1))))
		.reminder(new Prompt.Reminder(closes.minus(Duration.ofHours(1)), stillThere, closesSoon))
		.build());
```

- The question is posted as a warning at its `asksAt`, or at once without one, and taken back when the prompt ends. Without a question, a prompt only reminds.
- A reminder is posted as an information at its time. After a restart only the latest one that is due is posted, and none twice.
- Pressing an answer ends the prompt and runs the answer's action; at `dueAt` the default action runs, or, without one, the prompt just ends. Both get a `Deadline` with the prompt's key and subject.
- `ask` again with the same key replaces the prompt, its question taken back, such as after activity; `cancel(key)` calls it off.

The texts are yours, resolved in the reader's language when you ask; Yui keeps them with the prompt. A prompt's key is at most 64 characters, without `|`, `#` or `/`, since its buttons carry it.
