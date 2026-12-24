---
title: Several servers
description: Run one Yui for more than one Discord server, say which servers it serves, and give each its own files.
---

One Yui serves every Discord server it is invited to. Each server is on its own: it has its files, texts, roles, channels, panels, commands and data, and its own plugins switched on or off. A mistake in one server's files keeps only that server from starting. The bot, the database and the plugin jars are shared.

A Yui for one server needs none of this page.

## Which servers Yui serves

By default Yui serves every server that invites the bot. To serve only your own and those you choose, list them:

```yaml
# settings.yml
token: "${DISCORD_TOKEN}"
guild: "123456789012345678"
admit: listed
servers:
  home: "123456789012345678"
  friends: "234567890123456789"
```

With `admit: listed`, Yui leaves every other server as soon as it is invited there. `servers` also gives a server its name, lower-case letters, digits and `-`: the name of its folder and of its [webhooks](../configuration/index.md#settingsyml). A server without a name goes by its id.

`guild` is your own server. Its staff look after Yui itself: only there does `/yui update-check` exist, and `/yui reload` there reads `settings.yml` again and reloads every server, starting those that could not start before. In any other server, `/yui reload` reloads that server alone.

## Files for all, and files for one

The files in Yui's folder count for every server. A server's own files are in `servers/<name>/`, in the same places, and go over the shared ones:

```text
settings.yml
languages.yml
style/palette.yml
plugins/
  onboarding.jar
  onboarding/settings.yml
servers/
  home/
    atlas/roles.yml
    channels/
  friends/
    settings.yml                    this server's locale and time zone
    style/palette.yml               its colours
    plugins/onboarding/settings.yml
```

A server's file needs only what differs. Sections and maps are merged entry by entry; any other value, a list among them, is replaced as a whole. An entry set to `null` is taken away from this server:

```yaml
# servers/friends/languages.yml, over the shared languages.yml
ru: null
```

Text files such as Assistant's `rules.md` are not merged: a server's own file is used instead of the shared one.

Keep in the shared files only what fits every server. Names and ids of roles and channels belong to one server, so `atlas/`, `channels/` and `panels/` usually go into `servers/<name>/`; an id of another server's channel is not found. `token`, `guild`, `admit`, `servers`, `intents`, `updater`, `web` and `persistence.yml` are Yui's own and are read from the shared files alone.

`/yui status file:settings` lists every setting of a file with the file it comes from, never its value. Name the file by its path without the extension, such as `plugins/feeds/feeds`.

## Plugins

A jar in `plugins/` is there for every server, and each server switches it on or off for itself: `/yui plugin disable <id>` concerns the server it is used in. Your own server keeps that in `plugins.yml`, any other in `servers/<name>/plugins.yml`, where you may write it before the server's first start:

```yaml
# servers/friends/plugins.yml
disabled: [assistant, feeds]
```

## What Yui knows about members

The languages a person speaks follow them: someone who picked theirs in one server is greeted in it in the next, where Onboarding has it picked already. Tell your members so if you run Yui for servers of different owners. Everything else, such as being verified, interests, tickets, rooms and what Assistant's agents think of them, stays in the server it is from.

`/yui clear` has one server forget a member. Their languages stay, as they are the person's in every server.

In a direct message, Yui speaks for the server that last opened a conversation there with the member, and for your own server before any did. The buttons of a single message, such as a notice, stay with the server that sent it. Its commands exist in servers only.

## When a server is removed

When Yui is removed from a server, that server stops. Its files and data stay, and are there again when Yui is invited back. To delete them, remove `servers/<name>/` and drop the server's schema, `server_<id>`, from the database.
