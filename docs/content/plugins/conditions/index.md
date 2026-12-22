---
title: Conditions and audiences
description: Add a condition server owners can use in requires lists, and audiences built from it.
---

A condition is a `ConditionType` bean. It names itself, says what it is about and reads its settings from the `requires:` line:

```java
@Component
@RequiredArgsConstructor
public final class VerifiedCondition implements ConditionType.Single<Actor, VerifiedCondition.Settings> {
	private final OnboardingService onboarding;

	@Getter
	public static final class Settings {
		private final boolean verified;

		@JsonCreator
		public Settings(@JsonProperty("verified") boolean verified) {
			this.verified = verified;
		}
	}

	@Override
	public @NotNull String name() {
		return "verified";
	}

	@Override
	public @NotNull Class<Actor> subject() {
		return Actor.class;
	}

	@Override
	public @NotNull Class<Settings> settings() {
		return Settings.class;
	}

	@Override
	public @NotNull Outcome holds(@NotNull Actor subject, @NotNull Settings settings) {
		return Outcome.when(onboarding.isVerified(subject.getUser().getIdLong()) == settings.isVerified());
	}
}
```

`Actor` is the member: their user, their membership of the server and what Yui knows of them. Settings are a class of their own, read through the constructor marked `@JsonCreator`; settings of one field read the line's value directly. A plugin's condition is named with its id, in configs as in its own audiences: `onboarding:verified: true`.

## Say why it refuses

A member a condition refuses reads that they do not meet the requirements. To tell them what is missing, fail with a `Reason`, a class nested in the condition:

```java
public static final class NotVerified implements Reason {
}

return onboarding.isVerified(subject.getUser().getIdLong()) ? Outcome.pass() : Outcome.fail(new NotVerified());
```

Its text is one of the plugin's own, `<id>.conditions.<condition>.<reason>` in kebab case, which a server owner translates in the plugin's `messages/<locale>/conditions.yml`:

```java
@Messages("onboarding.conditions")
public interface ConditionMessages {
	Verified verified();

	interface Verified {
		@Default("Finish the onboarding first.")
		Message notVerified();               // onboarding.conditions.verified.not-verified
	}
}
```

What the reason's `values()` answers is inserted into the text by name. A reason without a text shows the command's `denied` text, else Yui's.

## Roles that stand for a condition

Where a role says the same as a condition, a channel whose entry names only that condition is kept by the role's overwrite instead of one overwrite per member, which keeps large channels within Discord's 100 overwrites (see [Roles or members](../../running/channels/index.md#roles-or-members)). A condition type says which roles by implementing `RoleBackedCondition` with the same settings:

```java
public final class VerifiedCondition implements ConditionType.Single<Actor, VerifiedCondition.Settings>,
		RoleBackedCondition<VerifiedCondition.Settings> {
	private final VerifiedMembers members;

	@Override
	public @NotNull Optional<List<RoleRef>> roles(@NotNull Settings settings) {
		return settings.isVerified() ? members.role().map(List::of) : Optional.empty();
	}
}
```

A member who holds any of the roles passes the condition. Answer nothing when no role says it, such as `onboarding:verified: false`, or a value without a role. A condition that lists values, any of which holds, answers the role of each through `RoleBackedCondition.all(settings.getItems(), picks::role)`, which answers nothing as soon as one value has no role. The roles come from what your [fact source](../facts/index.md) gives, so a role and its condition say the same.

## Audiences

A plugin's own audiences are an `AudienceDefaults` bean; the server owner can change them in `plugins/<id>/audiences.yml`. Their names are bare and are used with the plugin's id:

```java
@Component
@RequiredArgsConstructor
public class OnboardingAudiences implements AudienceDefaults {
	private final ConfigReader reader;

	@Override
	public @NotNull Audiences defaults() {
		return new Audiences(Map.of("verified", reader.parse("- onboarding:verified: true", Requirements.class)));
	}
}
```

`audience: onboarding:verified` then works in any `requires:`. The plugin's conditions and audiences are removed when it stops.

## Checking requirements in code

A plugin that checks a `requires:` list of its own binds it once, with the parts its place supplies, and checks it through `RequirementChecks`, which builds the actor the same way for every caller: the user, their membership of Yui's guild (also in a direct message or another server) and what Yui knows of them.

```java
DeferredPlace place = conditions.deferredPlace("tickets.open.requires", settings.getRequires(),
		PermissionParts.ACTOR, PermissionParts.LOCATION);

checks.check(place, event).thenAccept(verdict -> {
	if (verdict.passed()) open(event);
	else replies.warning(event, RequirementFailedException.reason(verdict, texts).orElse(MESSAGES.denied()));
});
```

`PermissionParts.LOCATION` is where the member acts, a `Location`: whether in a server or a direct message, and the channel. Yui builds it the same way from a message and from an interaction, so `channels:`, `categories:`, `scope:` and `channel-type:` hold in a place of either. A condition type of your own about where takes `Location` as its subject.

`check` takes a member or only their user id, such as of one whose fact changed (the actor alone; a user who is not in Yui's guild is checked without a membership), a message (its author, and where it was written) or an interaction (who used it, and where), and completes once the conditions answered, without waiting on Discord; never `join()` it on a thread of JDA's.

A place bound with parts of the plugin's own, beside the actor and the location, checks a message with them: Yui builds the actor and the location, and the plugin adds its parts to that situation. A part the situation has already, the actor or the location among them, is refused, and the check fails.

```java
DeferredPlace triggers = conditions.deferredPlace("assistant.agents.helper.triggers", entry.getTriggers(),
		PermissionParts.ACTOR, PermissionParts.LOCATION, TriggerParts.HEARD);

checks.check(triggers, message, situation -> situation.and(TriggerParts.HEARD, heard)).thenAccept(verdict -> {
	if (verdict.passed()) answer(message);
});
```
