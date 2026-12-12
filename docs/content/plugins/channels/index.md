---
title: Channel access
description: Keep a channel your plugin makes open to the members a requires list lets in, and tell Yui when a fact you own changes.
---

A plugin that makes channels, such as a room or a ticket, lets Yui keep who may see them with `ChannelAccess`, the way Yui keeps the channels of [channels.yml](../../running/channels/index.md). Each member an entry lets in gets an overwrite of their own, `@everyone` is shut out, and Yui checks again when members' facts or roles change:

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

`keep` binds the entries' `requires:` lists at once, so a list that names an unknown condition, or one about an interaction, throws with its path. Keeping a channel again replaces its entries. A deleted channel is let go by itself, and when the plugin stops, every channel it keeps is let go: the overwrites stay as they are until it keeps them again. Taking access from more members at once than the server allows waits for an operator's confirmation, as for `channels.yml`, because a stopped plugin's condition lets nobody in. A change a member chose, such as a room's owner closing it to invited members, passes `AccessChange.CHOSEN`, and whoever loses access loses it at once:

```java
access.keep(room.getIdLong(), "rooms." + room.getId() + ".access", invitedOnly, AccessChange.CHOSEN);
```

## Facts

What Yui checks is only as fresh as what it hears. A plugin that owns a fact about members, something a condition of its own reads, publishes `FactChangedEvent` once the change is stored, whether or not the fact gives a role:

```java
members.save(new VerifiedMemberEntity(member, clock.instant()));
events.publishEvent(new FactChangedEvent(member, "onboarding:verified"));
```

Yui checks that member again on every kept channel once the transaction commits. Name the fact as its condition is named. Yui publishes `FactChangedEvent` for languages; Onboarding for being verified, Interests for picks.
