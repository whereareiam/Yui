---
title: Conversations
description: How Yui talks to members in private, in direct messages, private threads, temporary channels or temporary voice channels.
---

A conversation is Yui talking with one or more members for one purpose, such as onboarding, out of everyone else's sight. It happens in one of four types, tried in the order `via` says until one works:

| Type | Where | Needs |
| --- | --- | --- |
| `direct` | a direct message | members who accept messages from server members |
| `thread` | a private thread | `defaults.thread.parent`, the bot allowed to create private threads there |
| `channel` | a temporary channel | `defaults.channel.categories`, the bot allowed to manage channels and permissions there |
| `voice` | a temporary voice channel, with its text chat | `defaults.voice.categories`, the bot allowed to manage channels and permissions there |

`voice` is only used by a plugin that asks for it, such as one that gives members rooms to talk in; it is never in `via` by default.

```yaml
types:
  direct:
    enabled: true
  thread:
    enabled: true
    archive: 1h
    invitable: false
  channel:
    enabled: true
  voice:
    enabled: true
defaults:
  via: [direct, thread, channel]
  mention: true
  staff: staff
  close:
    idle: 15m
    after: 2h
    warn: 30s
    remind: []
  limit:
    open: 1
    cooldown: 10m
  transcript:
    audit: true
    member: false
  thread:
    parent: onboarding
  channel:
    categories: [conversations]
    access: []
  voice:
    categories: [rooms]
    limit: 0
    empty: 1m
    access: []
```

`types` says which types this server allows, and Discord's own settings of a thread. `defaults` says how a conversation behaves: the settings every type shares, then a group for each type, which a plugin may change for its own conversations field by field.

- `types.<type>.enabled: false` never uses a type. `types.thread.archive` (`1h`, `24h`, `3d` or `1w`) is how long a thread stays without messages before Discord archives it, and `invitable` lets the members in it add others.
- A thread needs `defaults.thread.parent`, a channel and a voice channel at least one of their group's `categories`, before it can open, unless the plugin names them itself for its own conversations; the categories are tried in order, and a full one (Discord allows 50 channels in one) is skipped for the next.
- `defaults.channel.access` and `defaults.voice.access` let more members into every such channel, as entries of [`channels/`](../channels/index.md) do, besides its people and staff; `defaults.voice.limit` is the most members a voice channel takes (0 for none, up to 99).
- `staff` are roles that see every conversation and can help in it. `parent`, `categories` and `staff` are [Atlas](../atlas/index.md) names or ids; a name may stand for several categories or roles.
- `close` closes a conversation once nobody wrote or clicked in it for `idle`, or once it was open `after` that long, posting a warning `warn` before. The warning has **Keep open**; pressing it, writing in the conversation or clicking one of its buttons keeps it open, and the warning goes. `remind` posts a reminder after each of its quiet times, such as `[12h, 20h]`, that names when the conversation closes. Their texts are `close.title`, `close.description`, `close.keep-open` and `close.reminder.*` in `messages/<locale>/conversations.yml`, for every purpose that brings no texts of its own; Onboarding brings its own reminders.
- A voice conversation closes once nobody has been in its voice channel for `defaults.voice.empty`, bots aside, also when nobody joined it after it opened; it gets no warning, since nobody is there to read it. People talk rather than write in it, so `idle` and its `remind` reminders do not apply to it; `after` and its warning do.
- `limit` keeps a member to `open` conversations of a purpose at once, and waits `cooldown` after one closes before they get the next; the wait outlives a restart.
- `transcript` sends the conversation's messages to the audit trail, or to the members, when it closes. It holds only the messages written since this conversation opened, not the channel's earlier ones, each as it reads: its text, every embed's title, description and fields, and the options chosen in its menus.

A conversation outlives a restart of Yui: Yui keeps the conversations it has open in its database, with how long each has left before it closes and which reminders it got, and the plugin that opened one takes it up again where it was, without greeting anyone a second time. A kept conversation that nothing takes up when Yui has started, such as one whose onboarding ended while Yui was away, is closed then, its transcript included.

A temporary channel or voice channel lets in its people and the `staff` roles the way [`channels/`](../channels/index.md) keeps its channels: Yui gives each member let in a permission overwrite of their own and checks it again as their roles and facts change. A plugin may let in more, such as everyone who speaks a language, or everyone at all. A new channel opens shut to everyone but Yui until then, and closing deletes it. A private thread is not a channel of its own to Discord, so Yui adds its people and staff to it as members instead.

A conversation may have several people in it, and people may join or leave while it is open, as the plugin that opened it decides. A member who leaves the server leaves their conversations; one closes when nobody it is for is left.

A plugin may change any of this for its own purpose: onboarding, for one, keeps its conversation open until the member is done, however long that takes.
