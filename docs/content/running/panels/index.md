---
title: Panels
description: Keep messages in channels from files, such as the rules, give them buttons, and post or edit a message as Yui with /embed.
---

A panel is a message Yui keeps in a channel. You write panels in files, and Yui posts them in their channels and keeps them as the files say: the rules stay one message, edited in place when you change them; a guide in a chat channel stays at the bottom; a notice can be pinned. Plugins keep panels of their own the same way, such as a voice room's settings or a ticket's state. `/embed` posts or edits a single message as Yui, for anything you write once.

## Panels in files

Every file in `panels/`, beside `settings.yml`, holds any number of panels, by name. Group them as suits your server: one file per channel, per topic, in subfolders. A panel's name is unique across the files and is made of lower-case letters, digits and `-`. Without the folder Yui keeps no panel of its own.

```yaml
# panels/server.yml
rules:
  channel: rules
  kind: pinned
  translate: true

chat-guide:
  channel: chat
  kind: newest
  style: info
  newest:
    after: 15
    quiet: 2m
```

| Setting | Means | Default |
| --- | --- | --- |
| `channel` | The channel, an [Atlas](../atlas/index.md) name or its id. | needed |
| `kind` | `kept`: one message, edited in place. `pinned`: the same, and pinned in its channel. `newest`: kept at the bottom of a channel people talk in. | `kept` |
| `translate` | Adds **Read in my language**, which shows the panel to a member in their language, in a reply only they see. | `false` |
| `style` | The embed it is drawn with: one of `style/embeds.yml` by name, or one [written in place](../configuration/index.md#choosing-a-messages-embed). It inserts no values. | `primary` |
| `newest.after`, `newest.quiet` | A `newest` panel moves down once this many messages came after it and the channel was then quiet this long. | `15`, `2m` |
| `buttons` | Buttons under the panel, each setting off an action; see [Buttons](#buttons). | none |

A panel's texts are in `messages/<locale>/panels/`, in the file of the same path, under its name: `title`, `description` and `image`, an image's link. Each is optional, but a panel needs a title or a description to be posted.

```yaml
# messages/en-US/panels/server.yml
rules:
  title: "Server rules"
  description: |
    1. Be kind; no insults, slurs or harassment.
    2. Keep each channel to its topic.
```

The message shows the texts in the server's language; **Read in my language** shows them in the member's, from their onboarding. A language you have not written falls back as every Yui text does.

## Buttons

A panel may carry buttons, each setting off an action that Yui or a plugin offers, such as `tickets:open` of [Tickets](../tickets/index.md). They are under the panel in their order, five to a row, with **Read in my language** last.

```yaml
# panels/help.yml
help-guide:
  channel: help
  kind: newest
  buttons:
    - action: tickets:open
      with:
        topic: socialismus
      requires:
        - audience: customer
```

| Setting | Means | Default |
| --- | --- | --- |
| `action` | The action, `<plugin>:<name>`. The plugin's guide lists the actions it offers. | needed |
| `with` | What the action takes, as its guide describes. | nothing |
| `style` | How it looks: `primary` (blurple), `secondary` (grey), `success` (green) or `danger` (red). | `primary` |
| `requires` | Who may press it: a list of the conditions of [Permissions](../permissions/index.md), checked before the action's own. | everyone |

A member who does not meet `requires`, or whom the action itself turns away, is told why in a reply only they see. A message holds at most 25 buttons, **Read in my language** among them. **Read in my language** is itself an action of Yui's, `translate`, which you may also list among the buttons.

A button is labelled by its action, in the server's language. To label it yourself, write `buttons.<n>` among the panel's texts, counted from 0 in the order of the file:

```yaml
# messages/en-US/panels/help.yml
help-guide:
  title: "Need help?"
  buttons:
    0: "Ask the Socialismus team"
```

Yui checks every button when it starts, once all plugins have started: an action no plugin offers, a setting under `with` the action does not take, or a condition it does not know stops Yui, naming the file, the panel and the setting, such as `panels/help: help-guide.buttons[0].with.topc`. On `/yui reload` such a button fails the reload with the same message. A button whose plugin was switched off later answers that it is not available.

Buttons keep working after a restart: the click finds the panel and the button again from the message.

## Changing a panel

Change its file and run `/yui reload`, or restart Yui. A changed panel is edited in place, so its message and link stay; an unchanged one is left alone. A panel moved to another channel is posted there and its old message deleted. A panel taken out of the files has its message deleted. A panel's message deleted by hand is posted again. A panel in a thread that is archived or locked is left as it is until the thread is open again.

Panels of plugins are the plugins' own: `/yui reload` never deletes them, and a plugin that is switched off leaves its panels' messages where they are, their buttons answering that they are not available until it starts again.

## /embed

`/embed` posts a message as Yui in the channel it is used in. `/embed <link>`, with the link of a message Yui posted (**Copy Message Link**), edits it. Both open a dialog only you see: the title and text, then a style and an image link, then a preview with the button that posts or saves. Nothing goes out before that button. Its texts are in `messages/<locale>/embed.yml`.

By default `/embed` needs `audience: moderator` in a text channel or thread; change it under `embed` in `commands.yml`. A message from `/embed` is not a panel: it is posted once, and you edit it with `/embed <link>`.
