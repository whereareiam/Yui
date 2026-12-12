---
title: Posts
description: Keep messages posted from files, such as the rules, and post or edit a message as Yui with /embed.
---

Posts keeps messages posted for you. You write them in files, and Yui posts them in their channels and keeps them as the files say: the rules stay one message, edited in place when you change them; a guide in a chat channel stays at the bottom. `/embed` posts or edits a single message as Yui, for anything you write once.

## Posts in files

Every file in `plugins/posts/posts/` holds any number of posts, by name. Group them as suits your server: one file per channel, per topic, in subfolders. A post's name is unique across the files.

```yaml
# plugins/posts/posts/server.yml
rules:
  channel: rules
  kind: kept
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
| `kind` | `kept`: one message, edited in place. `newest`: kept at the bottom of a channel people talk in. | `kept` |
| `translate` | Adds **Read in my language**, which shows the post to a member in their language, in a reply only they see. | `false` |
| `style` | An embed of `style/embeds.yml`: `primary`, `secondary`, `success`, `warning`, `error` or `info`. | `primary` |
| `newest.after`, `newest.quiet` | A `newest` post moves down once this many messages came after it and the channel was then quiet this long. | `15`, `2m` |

A post's texts are in `messages/<locale>/posts/`, in the file of the same path, under its name: `title`, `description` and `image`, an image's link. Each is optional, but a post needs a title or a description to be posted.

```yaml
# plugins/posts/messages/en-US/posts/server.yml
rules:
  title: "Server rules"
  description: |
    1. Be kind; no insults, slurs or harassment.
    2. Keep each channel to its topic.
```

The message shows the texts in the server's language; **Read in my language** shows them in the member's, from their onboarding. A language you have not written falls back as every Yui text does.

## Changing a post

Change its file and run `/yui reload`, or restart Yui. A changed post is edited in place, so its message and link stay; an unchanged one is left alone. A post moved to another channel is posted there and its old message deleted. A post taken out of the files has its message deleted. A post's message deleted by hand is posted again.

## /embed

`/embed` posts a message as Yui in the channel it is used in. `/embed <link>`, with the link of a message Yui posted (**Copy Message Link**), edits it. Both open a dialog only you see: the title and text, then a style and an image link, then a preview with the button that posts or saves. Nothing goes out before that button.

By default `/embed` needs `audience: moderator` in a text channel or thread; change it in `plugins/posts/commands.yml`. A message from `/embed` is not kept: it is posted once, and you edit it with `/embed <link>`.
