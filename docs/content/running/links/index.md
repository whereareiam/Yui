---
title: Links
description: Give members with a linked account roles and channels of their own, and ask for the account while they onboard.
---

Other plugins let members link an account, such as [Identica](../identica/index.md) the ones on your Minecraft networks. Links does what is the same for all of them: roles and channels follow who is linked, and [Onboarding](../onboarding/index.md) can ask for the account.

What can be linked is named `<plugin>:<name>`; Identica's network `lantern` is `identica:lantern`. The plugin that links an account keeps who linked it; Links stores nothing and has no settings of its own.

## The condition

`links:linked` holds for a member with at least one account linked. Write it wherever Yui takes conditions, such as on a [role](../channels/index.md#who-gets-a-role):

```yaml
# roles/members.yml
linked:
  when: [ { links:linked: identica:lantern } ]
```

or in any `requires:` list (see [Permissions](../permissions/index.md)):

```yaml
requires:
  - links:linked: identica:lantern            # or a list, any of which is enough
```

```yaml
requires:
  - not: { links:linked: identica:lantern }   # for those who still have to link
```

Until a plugin has told Links who is linked, which for Identica is when the network connects, nobody can tell: roles stay as they are, and neither the condition nor its `not` lets anyone pass. A channel stays open to linked members in that time too when a role has the same condition as its `when`, since the channel is then kept by that role (see [Roles or members](../channels/index.md#roles-or-members)).

`/clear` makes Yui forget that a member is linked, and with it the roles that follow, but the link itself is the other plugin's: unlink the account too, or the roles come back the next time that plugin tells its links.

## Asking in onboarding

With Onboarding, Yui can ask members to link their accounts while they onboard. List the step `links` in Onboarding's settings, with what to ask for:

```yaml
# plugins/onboarding/settings.yml
steps:
  - group: profile
    steps: [languages, interests]
  - group: accounts
    earlier-members: leave
    steps:
      - links: { accounts: [identica:lantern] }
```

| Setting | Meaning |
| --- | --- |
| `accounts` | what members are asked to link an account of, one after the other |
| `required` | whether a member goes on only once each of them is linked; `false` without it, which also lets them go on with **Not now** |

Where the step stands, whom it is asked and whether the members verified before are asked too is the [group's](../onboarding/index.md#steps) to say.

The step shows how to link, with a button that begins it or opens the page for it, and **Not now**, and Yui moves the member on by itself once the account is linked. **Not now** goes on without an account and is not there when the accounts are `required`. A member who is linked already is not asked.

- The time a member takes counts towards Onboarding's `follow-up.deadline`, which can kick, so give it enough time.
- With `earlier-members: ask-once`, Yui waits until it is known who is linked with every one of `accounts`, then opens a conversation with every verified member who has an account left to link, all in one go. They stay verified and are not asked again, whether they linked or not.
- While a plugin cannot tell who is linked, such as while a network is not connected, the step is shown all the same, and members can go on with **Not now**, or wait when the accounts are `required`.
- An account no running plugin links is not asked, even a `required` one, and verifying does not wait for it.

Onboarding installed or switched on while Links runs gets the step after `/yui plugin reload links`.

### Letting in linked members alone

`required` says how a member onboards, not what holds afterwards: they may unlink the account later. Give the role that opens your channels both conditions, so that it goes with the account and comes back with it:

```yaml
# roles/members.yml
verified:
  when:
    - onboarding:verified: true
    - links:linked: identica:lantern
```

## Changing how it looks

What `links:linked` answers whom it refuses is `conditions` in `plugins/links/messages/<locale>.yml`, in English, German and Russian. **Not now** is `journey.not-now` of Onboarding's messages. The rest of the step is the text of the plugin that links the account, for Identica `link` and `actions`.

## When nothing happens

A minute after Yui started, Links writes `No running plugin links …` to the log for each of the step's `accounts` that no running plugin links; a misspelled one in a `requires:` lets nobody pass. Check the spelling, and that the plugin runs in `/yui plugin`.
