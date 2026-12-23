---
title: Tickets
description: Let members open a private ticket about a topic, suggested by where they ask, with the topic's helpers in it.
---

Tickets lets a member ask a team for help in private. They use `/ticket`, or a button under a [panel](../panels/index.md#buttons), and Yui opens a private thread with them and the helpers of the ticket's topic. The topic is suggested by where they ask: a member using `/ticket` in a Socialismus channel gets Socialismus help proposed, and picks another if it is not right.

## Opening a ticket

`/ticket` opens a dialog only the member sees, with **Back** and **Next**:

1. **Topic**, from a menu, with the suggested topic already chosen.
2. **Anyone else?** No, or yes and whom: the others become openers too.
3. **Description**, through **Fill in**.
4. A preview with **Open ticket**.

The ticket is a private thread with its openers in it, named after its topic and the member, with its panel as the first message: the description, the openers, who claimed it and whether it closed, kept up to date, with **Manage** under it. A button opens the same dialog: the action `tickets:open`, with `topic:` for a topic chosen in advance, or without it to suggest one where the button is.

```yaml
# plugins/panels/panels/help.yml
socialismus-help:
  channel: s-help
  kind: newest
  buttons:
    - action: tickets:open
      with:
        topic: socialismus
```

### Opening through Assistant

An agent of [Assistant](../assistant/index.md) that names `tickets:open` in its `tools` opens a ticket when a member needs a human, such as when its knowledge does not cover their question:

```yaml
# plugins/assistant/agents/server.yml
helper:
  mode: help
  tools: [tickets:open]
```

The agent offers it, says about what, and opens it only once the member says yes. The ticket is always the member's own, the author of the message it answers, never someone else's: about the topic the agent names, or the topic suggested where the member wrote, with a description it writes from the conversation. It opens the way `/ticket` does, under the same thread parent and within `limit.open` and `limit.cooldown`; the agent tells the member where the ticket is, or why it did not open. Tickets works without Assistant; with it installed, it offers this tool. Assistant installed or switched on while Tickets runs offers it after `/yui plugin reload tickets`.

## Topics

`plugins/tickets/topics.yml` names the topics, in the order they are offered and suggested:

```yaml
# plugins/tickets/topics.yml
socialismus:
  suggest:
    - categories: [socialismus]
  access:
    - level: moderate
      requires: [ { role: socialismus-lead } ]
    - level: write
      requires: [ { role: socialismus-team } ]
    - level: read
      requires: [ { audience: moderator } ]

identica:
  suggest:
    - any:
        - categories: [identica]
        - channels: [beta-testers]
  thread: identica-tickets
  access:
    - level: write
      requires: [ { role: identica-team } ]

general:
  access:
    - level: moderate
      requires: [ { audience: moderator } ]
```

| Setting | Means | Default |
| --- | --- | --- |
| `suggest` | Where the topic is suggested: a list of the conditions of [Permissions](../permissions/index.md), all of which hold, checked for the member and where they ask, such as `categories:` and `channels:`. When several topics hold, the first in the file is suggested. | never suggested |
| `thread` | The channel the topic's tickets open under, an [Atlas](../atlas/index.md) name or an id. | the channel the ticket is asked for in |
| `access` | Who helps, as the access entries of [Channels](../channels/index.md): see below. | nobody |

Without `thread`, a ticket opens under the text channel it was asked for in, or that channel's own channel when asked in a thread. Asked anywhere else, such as in a voice channel or a forum, it opens under `settings.yml`'s `parent`, and without one under the default parent of [Conversations](../conversations/index.md), `defaults.thread.parent` in `conversations.yml`; with neither, it does not open.

A topic's name and description, shown in the menu and on the ticket, are its texts in `plugins/tickets/messages/<locale>/topics.yml`; a topic without a name is shown by its id:

```yaml
# plugins/tickets/messages/en-US/topics.yml
socialismus:
  name: "Socialismus help"
  description: "Questions about Socialismus, its setup and its bugs"
```

## Helpers and what they may do

A topic's `access` decides who is in its tickets and what they may do there, the way Yui keeps who may see a channel: Yui adds each member an entry lets in, takes out those it added once they no longer pass, and checks again when members' facts or roles change. A member who joins the team later is added to the topic's open tickets.

| Level | In the ticket | May |
| --- | --- | --- |
| `moderate` | added | everything, whoever claimed the ticket |
| `write` | added | answer; claim, move, add and remove people, pause auto-close and close while nobody has claimed it; after a claim, only the claimer and moderators do |
| `read` | not added | join it with **Manage → Join**, and read its transcript in the audit trail |

Openers close their ticket and open it again. **Manage** under the ticket's panel opens a panel only the presser sees, with the controls of what they may do: **Claim** or **Unclaim**, **Join**, **Pause auto-close** or **Resume auto-close**, **Close**, the member pickers **Add openers**, **Add helpers** and **Remove people**, and the topic menu **Move to another topic**. Above them, a helper reads what other plugins know of the openers, such as the account they have at your project (see [Details of a ticket's openers](../../plugins/ticket-details/index.md)); openers do not see it. **Add helpers** brings in someone the topic does not name; a helper the topic names comes back if removed. **Move** gives the ticket another topic: its helpers become the new topic's, its thread stays where it is, and the claim is let go.

When an opener writes after helpers did, Yui mentions the claimer, or without one the helpers who wrote since, unless the opener's message already replied to or mentioned them.

## Closing

A ticket closes in three ways:

- An opener, or someone who may act, presses **Manage → Close** and gives a reason, or none.
- A helper asks with `/solved` in the ticket. The openers get **Yes, close** and **No, still open**, which only they may press; Yes closes it in the name of the opener who pressed it, and nobody answering closes it after `close.solved`. An opener writing in the ticket instead calls the question off.
- Nobody writes for `close.idle`. A warning comes `close.warn` before, with **Keep open**; a message or Keep open keeps it open. **Pause auto-close** stops this until it is resumed, also across a restart.

A ticket also closes once no opener is left in it. A closed ticket's thread is archived and locked, with a closing message that says who closed it and why; its panel shows the reason, and **Manage** under it offers **Reopen** to its openers and those who may act. Its transcript goes to the audit trail and to each opener in a direct message.

## Settings

```yaml
# plugins/tickets/settings.yml
parent: tickets
close:
  idle: 3d
  warn: 1d
  solved: 1d
limit:
  open: 3
  cooldown: 10m
embeds:
  open: primary
  closed: secondary
  closing: secondary
```

| Setting | Means | Default |
| --- | --- | --- |
| `parent` | The channel tickets open under when the topic names none and they were asked for outside a text channel, an Atlas name or an id. | `conversations.yml`'s `defaults.thread.parent` |
| `close.idle`, `close.warn` | A ticket closes after this long without messages, with a warning this long before. Leave `idle` out to never close that way. | `3d`, `1d` |
| `close.solved` | How long a ticket stays open after `/solved` when nobody answers. | `1d` |
| `limit.open` | How many tickets a member may have open at once, as an opener. | `3` |
| `limit.cooldown` | How long after one of a member's tickets closes the next may open. | none |
| `embeds.open`, `embeds.closed` | The embed of a ticket's panel while it is open and once it is closed, by name or [written in place](../configuration/index.md#choosing-a-messages-embed). It may insert `{number}`, `{topic}`, `{description}`, `{openers}` and `{claimer}`, a closed one's also `{reason}`. | `primary`, `secondary` |
| `embeds.closing` | The embed of the message that says who closed the ticket; it may insert `{number}`, `{member}` and `{reason}`. | `secondary` |

`/ticket` and `/solved` are configured in `plugins/tickets/commands.yml`; by default anyone may use `/ticket` in the server, and `/solved` works in threads, for the ticket's helpers. A ticket outlives a restart of Yui and a stop of the plugin. The audit entries are `tickets.opened`, `.closed`, `.reopened` and `.moved`, in the moderation category, and each closed ticket's transcript is `conversation.transcript`. The texts are in `plugins/tickets/messages/<locale>/`: `commands.yml`, `ticket.yml`, `actions.yml` (the labels of Manage and its controls), `settings.yml` (the thread's name), `topics.yml` (also the names in the Move menu) and `audit.yml`.
