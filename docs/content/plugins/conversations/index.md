---
title: Conversations
description: Talk with members in private through Yui's conversations, with parts for the people in them, voice channels with who is present, and take them up again after a restart.
---

A conversation is Yui talking with people for one purpose, out of everyone else's sight: in a direct message, a private thread, a temporary channel or a temporary voice channel, as [`conversations.yml`](../../running/conversations/index.md) allows. Onboarding greets each new member in one. Your plugin opens them through `ConversationService`, and Yui closes them when they go quiet, writes their transcripts and keeps them over a restart.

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

`ConversationOptions` changes `conversations.yml`'s defaults for your purpose. What every type shares: the types to try (`via`), whether the people are mentioned, staff roles, closing, limits, the transcript, and the texts (the thread's or channel's name, its first message and what its people read before it closes). And a group for each type, read only when that type is tried. A group mirrors the file's `defaults.<type>`, and each setting it names replaces the file's, while each it leaves out stays the file's: a call that names only a category keeps the server's access entries.

| Group | Settings |
| --- | --- |
| `thread(ThreadOptions)` | `parent`, the channel the thread is made under |
| `channel(ChannelOptions)` | `category`, the one it is made in, in place of the file's list, and `access`, whom else it lets in (an empty list: nobody else) |
| `voice(VoiceOptions)` | `category`, `access`, `limit` (1 to 99, or 0 for none) and `empty`, how long it stands empty before it closes |

```java
ConversationOptions.builder()
		.via(List.of(ConversationType.THREAD, ConversationType.CHANNEL))
		.thread(ThreadOptions.builder().parent(ChannelRef.of("tickets")).build())
		.channel(ChannelOptions.builder().category(CategoryRef.of("tickets")).build())
		.build();
```

## Kinds of conversation

`Conversation` has what every conversation has: its purpose, people and parts, type, channel, `send`, `add` and `remove`, its closing and `isOpen`. What only some have is on its kind, one per type: `DmConversation`, `ThreadConversation`, `ChannelConversation` and `VoiceConversation`. `open` may try several types, so switch on what it gave:

```java
conversations.open("tickets", people, options).thenAccept(conversation -> {
	switch (conversation) {
		case ThreadConversation thread -> thread.rename("ticket-" + number);
		case ChannelConversation channel -> channel.access(List.of(helpers));
		default -> { }
	}
});
```

A thread, channel and voice conversation can be renamed; a channel and voice conversation have `access`; only a voice conversation has who is present and a member limit. `reopen` gives a `ThreadConversation`, since only threads open again.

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

## Who gets in

A thread lets in its people and the staff's members as thread members. A channel or voice channel is kept by [Authority](../channels/index.md), like the channels of `channels/`: its people and staff get in at the level of the type (`write` for a channel, `voice` for a voice channel), and so does whoever the `access` entries of its group let in. An entry without `requires:` is for everyone and becomes the channel's `@everyone` overwrite.

```java
room.access(List.of(new AccessEntry(AccessLevel.VOICE, reader.parse("- language: [de]", Requirements.class), null, null)));
room.access(List.of());   // only its people and staff
```

`access` replaces your entries while the conversation is open, and whoever no longer passes loses access at once; adding or removing people keeps the channel again too. `rename` gives a thread or channel another name, and `limitUsers` a voice channel another member limit; only what differs goes to Discord, which allows a channel few renames.

## Voice conversations

A voice conversation is a temporary voice channel with its own text chat, for talking rather than writing. Only a call that names `ConversationType.VOICE` in `via` opens one.

```java
static final ConversationPart OWNER = ConversationPart.builder("owner").counted(true).build();

conversations.open("rooms", Map.of(ownerId, OWNER), ConversationOptions.builder()
		.via(List.of(ConversationType.VOICE))
		.voice(VoiceOptions.builder()
				.category(CategoryRef.of("rooms"))
				.limit(5)
				.access(List.of(new AccessEntry(AccessLevel.VOICE, Requirements.none(), null, null)))
				.build())
		.texts(new ConversationOptions.Texts(owner.getEffectiveName() + "'s room", null, null))
		.build());
```

Its people are only those you name, with their parts. Anyone else its access lets in may join, and is then *present* without being a person of it: `getPresent()` gives everyone in the voice channel now, bots left out, in the order they came, so the first is the one in it longest. Those already in it when Yui took it up after a restart come after the others. `ConversationVoiceJoinedEvent` and `ConversationVoiceLeftEvent` tell you who comes and goes, with the `VoiceConversation` and the member's id. Leaving the channel takes nobody's part, so what happens when its owner leaves is yours to decide:

```java
@EventListener
public void onLeft(ConversationVoiceLeftEvent event) {
	VoiceConversation room = event.getConversation();
	if (room.partOf(event.getMember()).filter(OWNER::equals).isPresent()) handOver(room);
}
```

It closes on its own once it stood empty for the `empty` of its group, also when nobody joined after it opened. Messages in its chat do not keep it open, so `close.idle` and its reminders do not apply to it; `close.after` and its warning do. The empty wait is a stored deadline, so a restart neither resets nor loses it.

## Closing

A conversation closes when your code calls `ConversationService.close`, and on its own as its options say: after nobody wrote or clicked in it for `idle`, or after it was open for `after`, with a warning `warn` before that carries **Keep open**, and a reminder after each quiet time of `remind`; a voice conversation also after it stood empty for its group's `empty`. A message, a click on one of its components, or Keep open calls the close off. Only the people in the conversation when they press may use Keep open; anyone else reads Yui's refusal. These are [prompts and deadlines](../scheduling/index.md) of its channel, so a restart neither resets nor loses them.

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

- `pauseClosing()` stops it closing on its own, also once it stands empty, until `resumeClosing()`; the pause outlives a restart.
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

`resume` gives back every conversation of the purpose as it was, without greeting anyone again, each with the options you give for it. A channel or voice conversation is kept by Authority again with the `access` of its group, as those options and the file give it, as a checked change; its name and member limit stay as they are, so call `rename` or `limitUsers` if yours changed. A voice conversation learns who is present from its channel, and starts its empty wait if nobody is. One whose channel is gone is left out. Once Yui has started, the kept conversations nobody took up are closed, transcripts included.
