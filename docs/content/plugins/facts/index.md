---
title: Facts and roles
description: Keep a fact about members, such as being verified, and let roles and channels follow it.
---

A fact is something a plugin knows about members and keeps in its own table: that they are verified, which items they picked. Roles follow facts one way, and the server owner says which: a role's `when` in [`roles/`](../../running/channels/index.md#who-gets-a-role) names a condition about the fact. The plugin never names or changes roles; it says when the fact changes, and Yui gives and takes them.

## A fact source

A `FactSource` bean names its fact and forgets a member whose profile is cleared:

```java
@Component
@RequiredArgsConstructor
public class VerifiedMembers implements FactSource {
	private final VerifiedMemberRepository members;
	private final Facts facts;

	@Override
	public @NotNull String fact() {
		return "onboarding:verified";
	}

	@Override
	public void forget(long member) {
		members.deleteById(member);
	}
}
```

Name the fact as the [condition](../conditions/index.md) that reads it is named, with the plugin's id: `onboarding:verified` is the fact and the condition. A `when` takes only conditions with a fact, since nothing else tells Yui when to check again.

## When the fact changes

Store the change, then tell Yui:

```java
members.save(new VerifiedMemberEntity(member, clock.instant()));
facts.changed(member, this);
```

Yui publishes `FactChangedEvent`, so whatever depends on the member's facts is checked again, such as who may see a [kept channel](../channels/index.md), and once the change is committed it checks the roles whose `when` names the fact. Only roles the member does not hold as they should change; the reason in Discord's audit log and Yui's log is the role's conditions, such as `interests:picked`, and the changes of one check are posted together as the audit entry `member.role`.

## What Yui does on its own

- A member who joins, also one who rejoins, gets every role whose `when` they pass.
- `/yui clear` has every source forget the member and publishes `FactChangedEvent` for each fact, which takes the roles. A listener of `FluctlightClearedEvent` finds the facts forgotten already.
- A role removed by hand stays removed until a fact it follows changes again for the member or they rejoin.
- While a plugin is stopped, the roles that follow its facts stay as they are.

Yui's own languages are a fact too, named `language`. A plugin's sources go with it.
