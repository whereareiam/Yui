---
title: Plugins
description: Add plugins to Yui, switch them on and off, and give them their files.
---

A plugin is a jar in `plugins/`. Yui loads every jar there at startup, after the plugins it needs and those it can use, and gives each a folder of its own, `plugins/<id>/`, for its files:

```text
plugins/
  plugin-onboarding.jar
  plugin-interests.jar
  plugin-rooms.jar
  onboarding/
    settings.yml
    messages/de/journey.yml
  interests/
    groups/
plugins.yml           which plugins are switched off
```

`/yui plugin` lists them with their state: `enabled`, `disabled`, `waiting` for a plugin they need, or `failed` with the reason. `/yui plugin disable <id>` and `enable <id>` switch one off and on and remember it in `plugins.yml`; `reload <id>` stops and starts it again with its files read anew; `rescan` loads jars added since. A plugin's commands, texts, audiences and roles come and go with it. With [several servers](../servers/index.md), each switches plugins for itself.

A plugin cannot reach Yui's own code or another plugin's, only Yui's API and what a plugin it needs exports. Its libraries are downloaded into `libraries/` the first time it starts.

Plugins kept in Yui's repository:

- [Onboarding](../onboarding/index.md): a new member picks their languages and is verified.
- [Interests](../interests/index.md): members say what they are here for, in groups asked by conditions.
- [Assistant](../assistant/index.md): AI agents that answer in help channels from given knowledge and talk in chat channels.
- [Rooms](../rooms/index.md): members open voice channels of their own and run them from a panel.
- [Feeds](../feeds/index.md): releases, pull requests and news from GitHub, Forgejo, Modrinth and news feeds, posted by routes.
- [Links](../links/index.md): roles and channels follow who linked an account through another plugin, and onboarding asks for it.
- [Identica](../identica/index.md): members link their Minecraft accounts of networks that run Identica, and confirm their logins.
