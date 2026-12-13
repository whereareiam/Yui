---
title: Channel access
description: Keep a channel or private thread your plugin makes open to the members a requires list lets in, ask a member's level in it, and tell Yui when a fact you own changes.
---

A plugin that makes channels, such as a room or a ticket, lets Yui keep who may see them with `ChannelAccess`, the way Yui keeps the channels of [channels/](../../running/channels/index.md). Each member an entry lets in gets an overwrite of their own, or the role that stands for the entry gets one (see [Roles or members](../../running/channels/index.md#roles-or-members)), `@everyone` is shut out, and Yui checks again when members' facts or roles change:

```java
@Component
@RequiredArgsConstructor
public class Rooms {
	private final ChannelAccess access;

	public void opened(VoiceChannel room, Requirements whoMayJoin) {
		access.keep(room.getIdLong(), "rooms." + room.getId() + ".access", List.of(
				new AccessEntry(AccessLevel.VOICE, whoMayJoin, null, null)
		));
	}

	public void closed(VoiceChannel room) {
		access.release(room.getIdLong());
	}
}
```

An entry without `requires:` is for everyone and becomes the channel's `@everyone` overwrite, so a room open to everyone is one overwrite, not one per member. Entries that deny, such as `VOICE_CONNECT` for a kicked member, still win for the members they name.

`keep` binds the entries' `requires:` lists at once, so a list that names an unknown condition, or one about an interaction, throws with its path. Keeping a channel again replaces its entries. A deleted channel is let go by itself, and when the plugin stops, every channel it keeps is let go: the overwrites stay as they are until it keeps them again. Taking access from more members at once than the server allows waits for an operator's confirmation, as for `channels/`, because a stopped plugin's condition lets nobody in. A change a member chose, such as a room's owner closing it to invited members, passes `AccessChange.CHOSEN`, and whoever loses access loses it at once:

```java
access.keep(room.getIdLong(), "rooms." + room.getId() + ".access", invitedOnly, AccessChange.CHOSEN);
```

## Private threads

A private thread has no overwrites, so Yui keeps one by who is in it: each member an entry lets in at `write` or `moderate`, the levels that write in threads, is added to the thread, and taken out again once they no longer pass. `read` and `voice` entries, and entries for everyone, let nobody into a private thread. Members someone else added stay; Yui only takes out those it added.

```java
access.keep(thread.getIdLong(), "tickets.topics." + topic + ".access", topicAccess, AccessChange.CHOSEN);
```

## Levels

`level` tells the highest level a kept channel's entries give a member, checked as Yui would check them, for a plugin that lets members do more in its channel by their level:

```java
access.level(thread.getIdLong(), member)
		.thenAccept(level -> showPanel(level.filter(AccessLevel.MODERATE::equals).isPresent()));
```

It completes with nothing when no entry with a level lets the member in, or the channel is not kept, and like every check of requirements it never waits on Discord.

A channel that lives only as long as a talk with some members, such as a room or a ticket channel, can be a [conversation](../conversations/index.md) instead: Yui then makes it, keeps it with its people, staff and the entries you give, and deletes it when it closes.

## Facts

What Yui checks is only as fresh as what it hears. A plugin that owns a fact about members, something a condition of its own reads, is a [fact source](../facts/index.md) and tells Yui once the change is stored, whether or not the fact gives a role:

```java
members.save(new VerifiedMemberEntity(member, clock.instant()));
facts.changed(member, this);
```

Yui publishes `FactChangedEvent` and checks that member again on every kept channel once the transaction commits. Yui's languages, Onboarding's being verified and Interests' picks are fact sources.
