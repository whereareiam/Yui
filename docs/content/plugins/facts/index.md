---
title: Roles from facts
description: Keep a fact about members, such as being verified, and let Yui give and take the roles that follow it.
---

A fact is something a plugin knows about members and keeps in its own table: that they are verified, which items they picked. A role follows it one way. The plugin never changes roles itself: it says which roles a member holds for its fact, and Yui gives and takes them.

## A fact source

A `FactSource` bean names its fact, answers the roles of a member, and forgets a member whose profile is cleared:

```java
@Component
@RequiredArgsConstructor
public class VerifiedMembers implements FactSource {
	private final VerifiedMemberRepository members;
	private final ObjectProvider<OnboardingSettings> settings;
	private final Facts facts;

	@Override
	public @NotNull String fact() {
		return "onboarding:verified";
	}

	@Override
	public @NotNull List<FactRole> roles(long member) {
		RoleRef role = settings.getObject().getVerifiedRole();
		if (role == null) return List.of();

		return List.of(new FactRole(role, members.existsById(member), null));
	}

	@Override
	public void forget(long member) {
		members.deleteById(member);
	}
}
```

Name the fact as its condition is named, with the plugin's id. When the condition is a `RoleBackedCondition` answering the same roles, a kept channel whose entry names only it is opened to the role rather than to each member ([Conditions](../conditions/index.md#roles-that-stand-for-a-condition)). `roles` lists every role of the fact, held or not, so a role the member should no longer hold is taken; a role the server owner did not set is left out. The third value of a `FactRole` says what the role stands for when the fact has several, such as an item.

## When the fact changes

Store the change, then tell Yui:

```java
members.save(new VerifiedMemberEntity(member, clock.instant()));
facts.changed(member, this);
```

Yui publishes `FactChangedEvent`, so whatever depends on the member's facts is checked again, such as who may see a [kept channel](../channels/index.md), and once the change is committed it makes the member hold the roles `roles` answers. Only roles the member does not hold as asked change; the reason in Discord's audit log and Yui's log is the fact and the value, such as `interests:picked yui`, and the changes of one call are posted together as the audit entry `member.role`.

## What Yui does on its own

- A member who joins, also one who rejoins, gets the roles of every fact source.
- `/yui clear` has every source forget the member, takes the roles and publishes `FactChangedEvent` for each fact. A listener of `FluctlightClearedEvent` finds the facts forgotten already.
- A role removed by hand stays removed until that fact of the member changes again or they rejoin.

Yui's own languages are a fact source too, named `language`. A plugin's sources are asked while it runs and go with it.
