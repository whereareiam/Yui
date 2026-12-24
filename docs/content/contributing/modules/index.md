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
yui-installation/        what the servers of one Yui share: which servers it serves, their spaces, settings.yml's part
                         about Yui itself; with installation-api, what Yui's own modules know of it
yui-adapter-command/     commands on Incendo Cloud and JDA
yui-adapter-database/    Flyway, Hibernate and the persistence of the installation, of each server and of plugins' tables
yui-adapter-plugin/      the plugin host on Chassis: loading, the export layer, libraries through Attache
yui-adapter-web/         the web endpoint on the JDK's HTTP server: the webhooks plugins receive and answer
yui-launcher/            starts it all: Yui.jar
plugins/
  plugin-onboarding/     Onboarding, with onboarding-api for other plugins
  plugin-interests/      Interests
  plugin-assistant/      Assistant, with assistant-api for other plugins, and assistant-conversations, which plays
                         written conversations with real models by hand
  plugin-rooms/          Rooms
  plugin-tickets/        Tickets, with tickets-api for other plugins
  plugin-links/          Links, with links-api for the plugins that let members link accounts
  plugin-identica/       Identica, on Links
  plugin-feeds/          Feeds, with feeds-api for its sources
    feeds-source/        a plugin for each source (source-github, -forgejo, -modrinth, -rss), and source-common,
                         which each of them bundles
examples/plugin/         the example plugin
yui-gradle-plugin/       me.whereareiam.yui.plugin, which builds every plugin
build-logic/             the build's conventions
```

Dependencies point one way: the API depends on nothing of Yui's; `yui-common` implements it; `yui-common`, `yui-installation` and each adapter, which holds one technology, know each other only through `yui-api` and `installation-api`; the launcher assembles them. Plugins depend on the API alone, and on another plugin only through its `-api`.

Plugins see only `me.whereareiam.yui.api` of Yui, and the libraries the host hands them (Spring, JDA, Conditia, Semantica, Chassis, Jakarta Persistence and annotations, Jackson, and what their own methods name, such as Commons Logging and Micrometer for Spring). Whatever a plugin needs from Yui therefore belongs in `yui-api`; a plugin that reaches for `yui-common` will not load.

## One context for each server

Yui is one installation that serves one or more servers. The installation's context (`YuiApplication`) holds what they share: the connection to Discord, the database pool, the people and the languages they speak, the threads of the scheduler, the loaded plugin jars, the updater and the web endpoint. `ServerContexts` opens a context for each server (`ServerApplication`) with everything else: `yui-common`, the commands, the plugin host and the server's tables, in a schema of its own. It is no child of the installation's context, but is handed what it shares by name, so a bean collected by its type is always this server's.

A `Server` says whose context it is and where its files lie. `ServerEvents` hands a context the events of its own server and of its direct messages; nothing else attaches a listener to JDA. A channel or role is looked up in `HomeGuild`, never in all of Discord. The build checks both.

Configuration is read through a `ConfigPath`, the shared folder and the server's own as one place.

A plugin's beans live in a context of its own beneath its server's. Its jar is loaded once for all servers, unless a server runs it with other dependencies. Yui's `PluginPart`s register what it holds, in order: texts, conditions and audiences, listeners, commands, journeys and events, Atlas kinds, the channels it keeps through `ChannelAccess`, its deadline actions, the panels it keeps through `PanelService`, its fact sources and its webhook handlers, and undo it the last first when it stops, so its panels and channels are let go before its conditions leave. Its own `Scheduler` closes with its context, which cancels its jobs.

All timed and background work runs on Yui's one `Scheduler` (`DefaultScheduler`, a timer thread handing work to virtual threads); nothing starts executors or threads of its own, and the time is read from the `Clock` bean.
