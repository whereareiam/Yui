---
title: Modules
description: What each module of Yui owns and which way they depend on each other.
---

```text
yui-api/                 what plugins compile against: contracts, models, events, the plugin annotations
yui-common/              the standard implementation: configuration, texts, permissions and requirement checks,
                         conversations, journeys, the audit trail, facts and their roles, limits, Atlas, Authority
                         (channels/ and channel access), the scheduler, deadlines and prompts, actions, panels (panels/,
                         plugins' panels and /embed), the plugin parts that register a plugin's beans
yui-adapter-command/     commands on Incendo Cloud and JDA
yui-adapter-database/    Flyway, Hibernate and the persistence of Yui and of plugins' tables
yui-adapter-plugin/      the plugin host on Chassis: loading, the export layer, libraries through Attache
yui-adapter-web/         the web endpoint on the JDK's HTTP server: the webhooks plugins receive
yui-launcher/            starts it all: Yui.jar
plugins/
  plugin-onboarding/     Onboarding, with onboarding-api for other plugins
  plugin-interests/      Interests
  plugin-rooms/          Rooms
  plugin-feeds/          Feeds, with feeds-api for its sources
    feeds-source/        a plugin for each source (source-github, -forgejo, -modrinth, -rss), and source-common,
                         which each of them bundles
examples/plugin/         the example plugin
yui-gradle-plugin/       me.whereareiam.yui.plugin, which builds every plugin
build-logic/             the build's conventions
```

Dependencies point one way: the API depends on nothing of Yui's; `yui-common` implements it; each adapter depends on the API and on common for one technology; the launcher assembles them. Plugins depend on the API alone, and on another plugin only through its `-api`.

Plugins see only `me.whereareiam.yui.api` of Yui, and the libraries the host hands them (Spring, JDA, Conditia, Semantica, Chassis, Jakarta Persistence and annotations, Jackson's annotations). Whatever a plugin needs from Yui therefore belongs in `yui-api`; a plugin that reaches for `yui-common` will not load.

A plugin's beans live in a context of its own beneath Yui's. Yui's `PluginPart`s register what it holds, in order: texts, conditions and audiences, listeners, commands, journeys and events, Atlas kinds, the channels it keeps through `ChannelAccess`, its deadline actions, the panels it keeps through `PanelService`, its fact sources and its webhook receivers, and undo it the last first when it stops, so its panels and channels are let go before its conditions leave. Its own `Scheduler` closes with its context, which cancels its jobs.

All timed and background work runs on Yui's one `Scheduler` (`DefaultScheduler`, a timer thread handing work to virtual threads); nothing starts executors or threads of its own, and the time is read from the `Clock` bean.
