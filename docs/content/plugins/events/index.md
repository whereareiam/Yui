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

A listener that fails on any other event is logged with your plugin's id, and Yui and the other plugins carry on: a conversation still closes when your listener of `ConversationClosedEvent` throws. Only an event whose listeners may veto fails with its listener, and what it announced does not happen.

| Events | When |
| --- | --- |
| `FluctlightCreatedEvent` | Yui meets a user for the first time |
| `FluctlightLanguageChangedEvent`, `FluctlightAdditionalLanguageAddedEvent`, `…RemovedEvent` | a member's languages change |
| `FluctlightClearedEvent` | a member's profile is cleared (`/yui clear`) |
| `FactChangedEvent` | a fact about a member changed: Yui's languages, or a plugin's own fact, see [Facts and roles](../facts/index.md) |
| `ConversationOpenedEvent`, `ConversationClosedEvent` | a [conversation](../conversations/index.md) opens or closes, with why it closed |
| `ConversationVoiceJoinedEvent`, `ConversationVoiceLeftEvent` | a member joins or leaves a voice [conversation](../conversations/index.md)'s channel, with the `VoiceConversation` |
| `JourneyCompletedEvent`, `JourneyCancelledEvent`, `JourneyFailedEvent` | a journey ends |
| `JourneyStepsChangedEvent` | a journey's steps are known, once every plugin is attached and again when a plugin that brings one is attached later |
| `JourneySessionTimeoutEvent` | a journey was cancelled after its member did not answer for its `JourneyKeys.TIMEOUT_SECONDS`, counted from their last answer and kept over a restart |
| `MemberVerifiedEvent` (Onboarding) | a member finished onboarding |

Discord's own events come through JDA: a `ListenerAdapter` bean hears the events of the server it runs for, of the direct messages that belong to it and of the connection itself, and is removed when the plugin stops.

## The server's guild

Yui may serve [several servers](../../running/servers/index.md). Each that has your plugin on runs an instance of it, with its own beans, files and tables, so your code knows only one server. The JDA connection is shared by all of them: never attach a listener to it yourself, and look channels and roles up in `HomeGuild` rather than in JDA, where an id may be another server's.

Inject `HomeGuild` for the server's guild: `guild()` gives it, or `null` while Discord does not give it to Yui; `channel(type, id)` gives a channel or thread of it; `member(id)` retrieves one of its members from Discord and fails when the guild is not there or the user is not in it; `is(guild)` tells whether a guild is this one.

```java
home.member(event.getUserId()).thenAccept(member -> member.getGuild().addRoleToMember(member, role).queue());
```
