---
title: Conversations
description: Talk with members in private through Yui's conversations, with parts for the people in them, and take them up again after a restart.
---

A conversation is Yui talking with people for one purpose, out of everyone else's sight: in a direct message, a private thread or a temporary channel, as [`conversations.yml`](../../running/conversations/index.md) allows. Onboarding greets each new member in one. Your plugin opens them through `ConversationService`, and Yui closes them when they go quiet, writes their transcripts and keeps them over a restart.

## Opening one

```java
conversations.find(memberId, "rules-quiz")
		.map(CompletableFuture::completedFuture)
		.orElseGet(() -> conversations.open("rules-quiz", List.of(memberId), ConversationOptions.builder()
				.texts(new ConversationOptions.Texts("quiz-" + name, welcome, null))
				.build()))
		.thenAccept(conversation -> conversation.send("First question…"));
```

Every `open` opens a new conversation, unless a limit of the purpose keeps it closed: it then fails with a `ConversationRefusedException` that says why (`LIMIT`, `COOLDOWN`, or `NO_TYPE` when no allowed type opened). Code that wants a member's open one asks `find` first, as above. `findByChannel` gives the conversation held in a channel, such as the one a button was pressed in.

`ConversationOptions` changes `conversations.yml`'s defaults for your purpose: the types to try (`via`), the channel a thread is made under (`parent`), whether the people are mentioned, staff roles, closing, limits, the transcript, and the texts: the thread's or channel's name, its first message and what its people read before it closes.

## Parts

Everyone in a conversation has a part your code names. A part says whether the conversation is *for* them, `counted`: limits count it, `find` finds it by them, and it closes once nobody of a counted part is left. And whether they get the `transcript` when it closes. Everyone is let into the thread or channel, whatever their part.

```java
static final ConversationPart OPENER = ConversationPart.builder("opener").counted(true).transcript(true).build();
static final ConversationPart HELPER = ConversationPart.builder("helper").build();

conversations.open("tickets", Map.of(mara, OPENER, inna, HELPER), options);
conversation.add(kai, OPENER);
conversation.remove(inna);
conversation.people(OPENER);   // the openers' user ids
conversation.partOf(kai);      // Optional.of(OPENER)
```

`open` with a plain list of members gives everyone `ConversationPart.MEMBER`, which is counted and gets the transcript. Adding someone with a counted part holds them to the purpose's limit like a new conversation. A direct message stays between Yui and one member: nobody is added to it or taken out.

## Closing

A conversation closes when your code calls `ConversationService.close`, and on its own as its options say: after nobody wrote or clicked in it for `idle`, or after it was open for `after`, with a warning `warn` before that carries **Keep open**, and a reminder after each quiet time of `remind`. A message, a click on one of its components, or Keep open calls the close off. Only the people in the conversation when they press may use Keep open; anyone else reads Yui's refusal. These are [prompts and deadlines](../scheduling/index.md) of its channel, so a restart neither resets nor loses them.

What its people read then is your purpose's when you bring it: the third of `ConversationOptions.Texts` is a `ClosingTexts` with the reminder (with when it closes, and whether it is the last), the warning and the label of Keep open, each resolved for the reader it is given. A text it leaves out, returning `null`, is Yui's own of `conversations.yml`. Give the same texts to `resume`, so a conversation taken up after a restart reads the same.

```java
ClosingTexts quiz = new ClosingTexts() {
	public ClosingTexts.Text reminder(long reader, Instant closes, boolean last) {
		return new ClosingTexts.Text(texts.resolve(MESSAGES.title(), reader), texts.resolve(MESSAGES.left(), reader));
	}
};
conversations.open("rules-quiz", List.of(memberId), ConversationOptions.builder()
		.texts(new ConversationOptions.Texts("quiz-" + name, welcome, quiz))
		.build());
```

- `pauseClosing()` stops it closing on its own until `resumeClosing()`; the pause outlives a restart.
- `closeIfQuiet(Duration)` closes it, without a warning, unless someone writes within that time, also while its closing is paused, such as after asking whether a problem is solved.
- `touch()` counts as a message, for a button of yours that means the same, such as "No, still open".

A closed thread can be opened again with `ConversationService.reopen`, for instance from a button pressed in it; it is held to the limits like a new one. A closed channel is deleted, so only threads reopen. `ConversationOpenedEvent` and `ConversationClosedEvent` tell you when any conversation opens or closes; the latter's `getReason()` says why: `CLOSED` by code, `IDLE`, `OPEN_TOO_LONG`, `QUIET` after `closeIfQuiet`, `EMPTY` once nobody it is for is left, or `CHANNEL_GONE`. Onboarding, for one, meets its deadline when its conversation closed `IDLE`.

## After a restart

Yui keeps every open conversation, with its people and their parts, in its database. Take yours up as your plugin starts, in `enable`:

```java
public void enable(ExtensionContext context) {
	conversations.resume("tickets", kept -> options(kept.getChannel()))
			.thenAccept(taken -> taken.forEach(this::carryOn));
}
```

`resume` gives back every conversation of the purpose as it was, without greeting anyone again, each with the options you give for it. One whose channel is gone is left out. Once Yui has started, the kept conversations nobody took up are closed, transcripts included.
