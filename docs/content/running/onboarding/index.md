---
title: Onboarding
description: Greet new members in a private conversation, ask their languages and verify them.
---

Onboarding greets each new member in a [conversation](../conversations/index.md) of its own. They pick the language they speak best, which is already picked for someone who told Yui in [another server](../servers/index.md), then take the steps you list, such as any other languages they speak, read a closing text, and are verified: they get the roles that ask for it, and the condition `onboarding:verified: true` and the audience `onboarding:verified` hold for them. Other plugins bring steps, such as [Interests](../interests/index.md), which you list too. A verified member may be asked a step later: Onboarding then opens the same conversation, shows only that step and the closing text, and the member stays verified, is reminded but never meets the deadline, and is not posted to the audit trail.

```yaml
# plugins/onboarding/settings.yml
triggers:
  member-join: true
  member-cleared: true
earlier-members: ask-once
steps:
  - group: profile
    steps: [languages, interests]
follow-up:
  reminders: [12h]
  deadline:
    enabled: true
    after: 1d
    action: kick
welcome:
  channel: chat
  languages:
    de: chat-de
    ru: chat-ru
embeds:
  start: primary
  languages: primary
  end: success
  welcome: info
```

| Setting | Meaning |
| --- | --- |
| `triggers.member-join` | a member who joins starts onboarding |
| `triggers.member-cleared` | a member whose profile is cleared with `/yui clear` is no longer verified and starts again |
| `earlier-members` | the members who were there before and never finished: `ask-once` starts onboarding once for each of them, at the first start of Yui that finds them, and never again; `leave` leaves them to a trigger or `/yui verify` |
| `steps` | what a member is asked between the first step and the closing text, see [Steps](#steps); only the other languages without it |
| `follow-up.reminders` | how long after the member's last answer, a click or a message in their conversation, each reminder is posted there, in order |
| `follow-up.deadline` | `after` that long without an answer, the conversation closes and the onboarding ends; `action: kick` kicks the member, `nothing` leaves them unverified |
| `welcome.languages` | where a member who just got verified is welcomed in public: the chat of each language of `languages.yml`, by its name there (`de`, `en-US`), as an Atlas name or an id |
| `welcome.channel` | where members whose primary language has no chat in `welcome.languages` are welcomed; without it, they are not |
| `welcome.earlier-members` | whether a member whose onboarding began as one of the earlier members is welcomed too; `false` without it |
| `embeds` | the embed of each message, by name or [written in place](../configuration/index.md#choosing-a-messages-embed): `start`, the first step, which may insert `{member}` and `{language}`; `languages`, the step that asks for more languages; `end`, the last message; and `welcome`, the public welcome, which may insert `{member}` |

## Steps

Every member first picks their language and reads the closing text at the end. What comes between is yours to list, in groups that are taken in the order they are written:

```yaml
# plugins/onboarding/settings.yml
steps:
  - group: profile
    earlier-members: ask-once
    steps: [languages, interests]
  - group: accounts
    when: [ { language: [ru, de] } ]
    steps:
      - badges: { most: 3 }
```

| Setting | Meaning |
| --- | --- |
| `group` | the group's name, for you and the log; two groups cannot share one |
| `steps` | the steps, in order. `languages` is Onboarding's own, the others come from plugins, and a plugin's page names its step. A step that takes settings is written as a map of its id to them |
| `when` | whom the group is asked, a [requires list](../permissions/index.md) of any member conditions; everyone without it. It is checked as each step comes up, so it may follow from what the member answered before |
| `earlier-members` | the verified members who never saw a step of the group: `ask-once` asks each of them once, at the first start of Yui that finds them, and never again, whether they answered or not; `leave`, without it, leaves them alone |

A step you do not list is not asked, even when its plugin runs. A listed step whose plugin is not installed or is stopped is skipped. The log names both once Yui has started and after `/yui reload`, which also applies a changed list. Moving a step to another group or place asks nobody again.

To try a new step yourself first, keep the group on `leave` and use `/yui clear` on yourself; set `ask-once` when you are ready.

## The verified role

A role for verified members says so itself, in [`roles/`](../channels/index.md#who-gets-a-role):

```yaml
# roles/members.yml
verified:
  when: [ { onboarding:verified: true } ]
```

Yui gives it to a member who finishes onboarding, gives it back to one who rejoins, and takes it from a cleared profile.

## Welcome

Without `welcome`, nobody is welcomed. With it, a member who finishes onboarding and is verified gets a public welcome, "👋 Welcome: @member made it through verification and unlocked the chat. Welcome!", with the time. It is posted in the chat of their primary language, in that language, or else in `welcome.channel`, in `settings.yml`'s `locale`, and it pings only that member. Only a verification counts: a member who rejoins gets the role back without onboarding and is not welcomed again, a verified member asked a step again is not welcomed, and a member whose onboarding began as an earlier member is welcomed only with `welcome.earlier-members: true`. The texts are `welcome.title` and `welcome.description` of `settings.yml` in `plugins/onboarding/messages/<locale>/`.

The follow-up is the onboarding conversation's own [closing](../conversations/index.md): its `idle` is the deadline and its `remind` the reminders, so `close` of `conversations.yml` does not apply to it. The last reminder names the deadline when one follows.

An onboarding outlives a restart of Yui. Its conversation stays open, and the member carries on at the step they were on, on the same message, without a new one. Reminders and the deadline count from the member's last answer across the restart, and no reminder is sent twice. Stopping the plugin with `/plugin` puts its onboardings aside the same way; they carry on when it starts again.

Being verified is kept in Onboarding's own table, not in the role: a member who leaves and rejoins gets the role back without onboarding again, and a role taken away by hand stays away until the fact changes.

`/yui verify <user>` starts onboarding for a member by hand; by default only moderators may. The audit entries are `onboarding.started`, `.completed`, `.failed`, `.abandoned` (the member left) and `.timeout`.

The texts are in `plugins/onboarding/messages/<locale>/`: `journey.yml` holds what the member reads, including where your rules are, so each language can point to its own channel:

```yaml
# plugins/onboarding/messages/de/journey.yml
end:
  description:
    - "Danke {mention}, du bist verifiziert."
    - "Lies bitte die Regeln in <#123456789012345678>."
```

`journey.yml` also holds the reminders, which Onboarding brings to its conversation as its own (`reminder.title`, `reminder.description`, and `reminder.last` with `{deadline}`). `settings.yml` in that folder holds the kick reason (`deadline.kick`) and the welcome (`welcome.title`, `welcome.description` with `{member}`).
