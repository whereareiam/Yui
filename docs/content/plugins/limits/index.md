---
title: Cooldowns and quotas
description: Hold members back from doing something too often or spending too much, with cooldowns and quotas that can outlive a restart.
---

`Limits` keeps how much a subject took of a bucket. A `Limit` says how much a window allows; the window starts with the first take and lasts its length. A cooldown is one use a window; a quota allows a number of uses, or an amount of what its takes count, such as tokens:

```java
Limit ask = Limit.cooldown("assistant:ask", Duration.ofSeconds(30));
Limit questions = Limit.quota("assistant:questions", 20, Duration.ofDays(1)).stored();
Limit tokens = Limit.quota("assistant:tokens", 200_000, Duration.ofDays(1)).stored();
```

Name a bucket like a text, with the plugin's id. A limit is kept in memory, and starts anew when Yui restarts; `stored()` keeps it in Yui's database, for a limit members must not escape by waiting for a restart.

## Subjects

A window is kept per bucket and `Subject`: a member's own, or a shared subject that everyone who names it draws on, such as an agent's budget for the whole server. A shared subject is named like a bucket:

```java
Subject member = Subject.member(user.getIdLong());
Subject agent = Subject.shared("assistant:agent:" + name);
```

## Taking

`take` takes one use when anything of the window is left, and says how long to wait when nothing is; a take that is refused counts nothing:

```java
if (limits.take(questions, member) instanceof Allowance.Waiting waiting) {
	replies.warning(event, MESSAGES.tooMany(waiting.secondsLeft(clock.instant())));
	return;
}
```

`take` with an amount counts that amount instead. It counts the whole amount even when it goes past what the window allows, so the last take of a window may overspend it; the next take then waits for the window to end.

`check` answers whether anything is left without taking it. Use it for something that counts only when it ends, or whose amount is known only afterwards: Yui checks a purpose's conversation cooldown when a conversation opens and takes it when the conversation closes, and an answer that took tokens is checked before it is asked for and taken after, for the member and for the agent:

```java
if (!limits.check(tokens, member).allowed() || !limits.check(tokens, agent).allowed()) return;

int spent = answer(message);
limits.take(tokens, member, spent);
limits.take(tokens, agent, spent);
```

## Yui's own

- A command's `cooldown` in `commands.yml` is a cooldown in memory, bucket `command:<group>`, or the command's id without a group, for each member.
- A purpose's `limit.cooldown` in `conversations.yml` is a stored cooldown, bucket `conversation:<purpose>`, for each member, so it outlives a restart. How many conversations a member may have open at once is counted from the conversations themselves.
