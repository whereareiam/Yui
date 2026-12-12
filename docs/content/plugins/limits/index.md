---
title: Cooldowns and quotas
description: Hold members back from doing something too often, with cooldowns and quotas that can outlive a restart.
---

`Limits` keeps how often a subject, a member or a channel by id, used a bucket. A `Limit` says how many uses a window allows; the window starts with the first use and lasts its length. A cooldown is one use a window:

```java
Limit ask = Limit.cooldown("assistant:ask", Duration.ofSeconds(30));
Limit questions = Limit.quota("assistant:questions", 20, Duration.ofDays(1)).stored();
```

Name a bucket like a text, with the plugin's id. A limit is kept in memory, and starts anew when Yui restarts; `stored()` keeps it in Yui's database, for a limit members must not escape by waiting for a restart.

## Taking a use

`take` uses the bucket once when the limit allows it, and says how long to wait when it does not; a use that is refused counts nothing:

```java
if (limits.take(questions, member) instanceof Allowance.Waiting waiting) {
	replies.warning(event, MESSAGES.tooMany(waiting.secondsLeft(clock.instant())));
	return;
}
```

`check` answers the same without using the bucket, for something that counts only when it ends: Yui checks a purpose's conversation cooldown when a conversation opens and takes it when the conversation closes.

## Yui's own

- A command's `cooldown` in `commands.yml` is a cooldown in memory, bucket `command:<group>`, or the command's id without a group.
- A purpose's `limit.cooldown` in `conversations.yml` is a stored cooldown, bucket `conversation:<purpose>`, so it outlives a restart. How many conversations a member may have open at once is counted from the conversations themselves.
