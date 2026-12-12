---
title: Events
description: Listen to what happens in Yui and in other plugins, and react once a change is saved.
---

A plugin listens with Spring's `@EventListener`. It hears Yui's events, its own and those of every other plugin:

```java
@Component
public class Welcome {
	@EventListener
	public void onVerified(MemberVerifiedEvent event) {
		// grant what follows from being verified
	}
}
```

Changes to what Yui knows about a member publish two events: one before, named in the present (`FluctlightLanguageChangeEvent`), whose listeners may only veto, and one after, named in the past (`FluctlightLanguageChangedEvent`), once the change is saved. Listen to the after event with `@TransactionalEventListener`, so a side effect happens only for a change that was kept; a listener that fails is logged and does not undo the change.

| Events | When |
| --- | --- |
| `FluctlightCreatedEvent` | Yui meets a user for the first time |
| `FluctlightLanguageChangedEvent`, `FluctlightAdditionalLanguageAddedEvent`, `…RemovedEvent` | a member's languages change |
| `FluctlightClearedEvent` | a member's profile is cleared (`/yui clear`) |
| `FactChangedEvent` | a fact about a member changed: Yui's languages, or a plugin's own fact, see [Roles from facts](../facts/index.md) |
| `ConversationOpenedEvent`, `ConversationClosedEvent` | a [conversation](../conversations/index.md) opens or closes, with why it closed |
| `ConversationVoiceJoinedEvent`, `ConversationVoiceLeftEvent` | a member joins or leaves a voice [conversation](../conversations/index.md)'s channel, with the `VoiceConversation` |
| `JourneyCompletedEvent`, `JourneyCancelledEvent`, `JourneyFailedEvent` | a journey ends |
| `JourneySessionTimeoutEvent` | a journey was cancelled after its member did not answer for its `JourneyKeys.TIMEOUT_SECONDS`, counted from their last answer and kept over a restart |
| `MemberVerifiedEvent` (Onboarding) | a member finished onboarding |

Discord's own events come through JDA: a `ListenerAdapter` bean is registered with Yui's JDA and removed when the plugin stops.

## Yui's guild

Inject `HomeGuild` for the guild `settings.yml` names: `guild()` gives it, or `null` while Discord does not give it to Yui; `member(id)` retrieves one of its members from Discord and fails when the guild is not there or the user is not in it; `is(guild)` tells whether a guild an event comes from is Yui's.

```java
home.member(event.getUserId()).thenAccept(member -> member.getGuild().addRoleToMember(member, role).queue());
```
