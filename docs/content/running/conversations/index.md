---
title: Conversations
description: How Yui talks to members in private, in direct messages, private threads or temporary channels.
---

A conversation is Yui talking with one or more members for one purpose, such as onboarding, out of everyone else's sight. It happens in one of three types, tried in the order `via` says until one works:

| Type | Where | Needs |
| --- | --- | --- |
| `direct` | a direct message | members who accept messages from server members |
| `thread` | a private thread | a `parent` channel, the bot allowed to create private threads there |
| `channel` | a temporary channel | `categories`, the bot allowed to manage channels there |

```yaml
types:
  thread:
    parent: onboarding
  channel:
    categories: conversations
defaults:
  via: [direct, thread, channel]
  mention: true
  staff: staff
  close:
    idle: 15m
    after: 2h
    warn: 30s
  limit:
    open: 1
    cooldown: 10m
  transcript:
    audit: true
    member: false
```

- `types.<type>.enabled: false` never uses a type. A thread needs `parent`, a channel at least one category, before it can open; `thread.archive` (`1h`) is how long a thread stays without messages before Discord archives it.
- `staff` are roles that see every conversation and can help in it. `parent`, `categories` and `staff` are [Atlas](../atlas/index.md) names or ids; a name may stand for several categories or roles.
- `close` closes a conversation once it was `idle` for that long or open `after` that long, posting a warning `warn` before.
- `limit` keeps a member to `open` conversations of a purpose at once, and waits `cooldown` before they get the next.
- `transcript` sends the conversation's messages to the audit trail, or to the member, when it closes.

A conversation outlives a restart of Yui: Yui keeps the conversations it has open in its database, and the plugin that opened one takes it up again where it was, without greeting anyone a second time. A kept conversation that nothing takes up when Yui has started, such as one whose onboarding ended while Yui was away, is closed then, its transcript included.

A plugin may change any of this for its own purpose: onboarding, for one, keeps its conversation open until the member is done, however long that takes.
