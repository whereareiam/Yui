---
title: Getting started
description: Start Yui for your Discord server with the database it brings along.
---

Yui is a Discord bot for your server, and for [several](./servers/index.md) if you like. It knows its members and the languages they speak, opens private conversations with them, keeps an audit trail of what happens, gives roles that follow facts about members, such as a language they speak or a product they use, keeps the channels you declare open to exactly the members who should see them, and keeps panels, messages such as the rules, in their channels. Plugins add the rest: Yui's own **Onboarding** greets new members, **Interests** asks them what they are here for, **Rooms** gives members voice channels of their own, **Identica** links them with their Minecraft accounts.

## What you need

- Java 25.
- A Discord application with a bot, its token, and the bot invited to your server. In the Developer Portal, switch on the **Server Members** and **Message Content** intents: Yui asks for both.
- The id of your server (in Discord, right-click the server with developer mode on, then *Copy Server ID*).

## First start

Put `Yui.jar` into an empty folder, the folder Yui keeps its files in, and write `settings.yml` beside it:

```yaml
token: "${DISCORD_TOKEN}"
guild: "123456789012345678"
locale: "en-US"
```

Start it with the token in the environment:

```bash
DISCORD_TOKEN=... java -jar Yui.jar
```

On the first start Yui downloads its libraries into `.libraries/`, creates an H2 database in `database/` and connects to Discord. Once the bot shows as online in your server, `/yui status` answers. Any file Yui reads but you did not write takes its defaults: Yui never writes its configuration files, so the folder holds only what you decided.

To keep the files elsewhere than the folder Yui starts in, name it with `-Dapp.dir=/path/to/yui`.

## In an image

`Yui.jar` and the jars of Yui's own plugins are published to `https://registry.whereareiam.me/maven/packages` as `me.whereareiam.yui:yui`, `:plugin-onboarding`, `:plugin-interests`, `:plugin-rooms`, `:plugin-links` and `:plugin-identica`, each as the one jar it is. An image holds them in the folder Yui starts in, the plugins in `plugins/`, and downloads every library while it is built, so that a start needs no repository:

```bash
java -jar Yui.jar --fetch-libraries
```

It downloads Yui's libraries into `.libraries/` and those of every plugin in `plugins/` into `libraries/`, starts nothing and needs no `settings.yml`. A plugin added later brings its libraries at its first start, as outside an image.

## Next

- [Configuration](./configuration/index.md): every file, and what a missing one means.
- [Several servers](./servers/index.md): one Yui for more than one Discord server, and who may invite it.
- [Permissions](./permissions/index.md): who may use which command.
- [Channels](./channels/index.md): the channels Yui makes and who may see each.
- [Panels](./panels/index.md): messages Yui keeps in channels, such as the rules, and `/embed`.
- [Plugins](./plugins/index.md): adding Onboarding and other plugins.

## When it does not start

| What you see | Check |
| --- | --- |
| `Disallowed intents` in the log | Switch on **Server Members** and **Message Content** for the bot in the Developer Portal, or remove them from `intents:`. |
| The bot is online but answers nothing | `guild` is the id of the server the bot is in, and the bot was invited with the `applications.commands` scope. |
| `Yui serves no server` in the log | The bot is not in the server `guild` names, or no server could start; the lines above it say why. |
| `Not a version` for a plugin | The plugin was built without a version; rebuild it with Yui's Gradle plugin (see [Writing plugins](./plugins/index.md)). |
