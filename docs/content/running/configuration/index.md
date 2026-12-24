---
title: Configuration
description: The files in Yui's folder, what each decides and what a missing one means.
---

Yui reads its configuration from YAML files in its folder and never writes them. A file you do not write takes its defaults, and so does a setting a file leaves out. Values may name environment variables, `"${DATABASE_PASSWORD}"`, so secrets stay out of the files. `/yui reload` reads the files again without a restart. The files may be JSON instead, `settings.json` and the rest: Yui reads every file in the format of the settings file it finds, and refuses to start with both `settings.yml` and `settings.json`.

With more than one server, these files are shared by all of them, and each server changes what it wants in files of its own; see [Several servers](../servers/index.md).

```text
settings.yml          the bot's token, your server, others Yui serves, the default language, the updater, the web endpoint
atlas/                names for the server's roles, channels and categories, see Atlas
persistence.yml       the database
languages.yml         the languages members may say they speak
audiences.yml         named lists of conditions, see Permissions
audit.yml             where the audit trail is posted and how long it is kept
commands.yml          which commands are on and who may use them
conversations.yml     how Yui talks to members in private
authority.yml         how Yui keeps the channels of channels/, see Channels
channels/             the categories and channels Yui makes or takes over and who may see each
panels/               messages Yui keeps in channels, such as the rules, see Panels
style/
  palette.yml         named colours
  embeds.yml          how each kind of embed looks
messages/             texts, a folder or a file per language, see Texts
plugins/<id>/         each plugin's own files, the same shape
servers/<name>/       one server's own files, the same shape, see Several servers
```

Durations are written `30s`, `15m`, `2h`, `1d` or combined, `1h30m`. Roles, channels, categories, users and emoji are written as [Atlas](../atlas/index.md) names, or as ids in quotes. The server in `settings.yml` is always its id.

## settings.yml

```yaml
token: "${DISCORD_TOKEN}"
guild: "123456789012345678"
locale: "en-US"
time-zone: "Europe/Berlin"
intents: [GUILD_MESSAGES, MESSAGE_CONTENT, GUILD_MEMBERS, GUILD_PRESENCES, GUILD_VOICE_STATES, GUILD_EXPRESSIONS, SCHEDULED_EVENTS]
updater:
  interval: 1d
  check: [yui, plugins]
  warn: [updates, devBuilds]
web:
  port: 8080
```

| Setting | Default | Meaning |
| --- | --- | --- |
| `token` | none | The bot's token. |
| `guild` | none | The id of your own server, whose staff also look after Yui itself. |
| `admit` | `everyone` | Which other servers Yui serves: `everyone` who invites it, or only those `listed` in `servers`; see [Several servers](../servers/index.md). |
| `servers` | none | Names for servers, each with its id: `friends: "234567890123456789"`. |
| `locale` | `en-US` | The language of members who have not said theirs, and of the audit trail. |
| `time-zone` | `UTC` | The server's time zone, such as `Europe/Berlin`: conditions about the time and the date (`time:`, `date:`) hold in it, Assistant's `assistant:now` tells the time in it, and transcripts are named by it. |
| `intents` | as above | The gateway intents Yui asks Discord for. With `GUILD_PRESENCES`, Yui also knows who is online. |
| `updater.interval` | `1d` | How often Yui looks for new versions. |
| `updater.check` | `yui`, `plugins` | What it looks for. |
| `updater.warn` | `updates`, `devBuilds` | What it warns about in the log: a newer release, and for a development build a newer published development build. The audit trail's system category gets both either way. |
| `web.port` | none | The port Yui takes the webhooks of outside services on, such as [Feeds](../feeds/index.md)' GitHub App's, and the requests of services that wait for an answer. Without it Yui listens nowhere. |
| `web.address` | `0.0.0.0` | The address it listens on. |

With a port, Yui answers `POST` requests below `/webhooks/`, one path for each server and plugin that receives webhooks, such as `/webhooks/friends/feeds-github`, and nothing else. The server is named as in `servers`, or by its id when it has no name there. It speaks plain HTTP: put it behind a reverse proxy or an ingress that adds HTTPS, and make only `/webhooks/` public.

## persistence.yml

Without the file, Yui keeps its data in an H2 database at `database/yui`. For a database server:

```yaml
type: POSTGRESQL
host: "postgres.example.internal"
database: "yui"
username: "yui"
password: "${DATABASE_PASSWORD}"
```

`type` is `H2`, `POSTGRESQL` or `MARIADB`. A server's `port` defaults to 5432 for PostgreSQL and 3306 for MariaDB. `pool` sets the connections: `size: { min: 2, max: 10 }` and `timeouts: { connect: 30s, idle: 10m, lifetime: 30m }` are the defaults. Yui creates and updates its tables itself, and each plugin with tables does the same for its own. Every server but your own gets a schema for its tables, `server_<id>`, so the user needs the right to create schemas. MariaDB knows schemas only as databases, there `<database>_server_<id>`: grant the user everything on `` `yui\_%` `` beside `yui` when Yui serves more than one server.

## languages.yml

The languages members may say they speak, by Discord locale. A listed language is offered. A role for those who speak one is a role of `roles/` with `when: [ { language: de } ]` (see [Who gets a role](../channels/index.md#who-gets-a-role)).

```yaml
en-US:
  emoji: "🇺🇸"
de:
  emoji: "🇩🇪"
```

A language's button shows its emoji; without one, or with one Discord does not take, it shows the language's name in the member's language. The name is a text of `messages/<locale>/languages.yml`, under its locale (`de: { name: "Deutsch" }`); without one, Discord's own name for it is shown. Whether Yui has texts in a language is a separate matter: members may speak a language Yui does not translate to.

## style/

`palette.yml` names colours. `embeds.yml` holds Yui's embeds by name: Yui's own kinds (`primary`, `secondary`, `success`, `warning`, `error`, `info`), those plugins ship under their id (`feeds:issue`, `feeds:star`), and any of your own that a plugin's settings name.

```yaml
# style/palette.yml
brand: "#B57E3F"
```

```yaml
# style/embeds.yml
primary:
  color: brand
  timestamp: true
error:
  color: "#E03131"
"feeds:star":
  color: yellow
my-issue:
  extends: "feeds:issue"
  description: "Milestone: {github.issue.milestone.title}"
```

An embed has these slots; each is optional:

| Slot | What it is |
| --- | --- |
| `extends` | An embed whose slots this one takes where it leaves its own unset. |
| `color` | A palette name or a hex value. |
| `author` | `name`, `url` and `icon`: the line above the title. |
| `title`, `link` | The title, and the address it links. |
| `description` | The text below the title. |
| `fields` | A list of `name`, `value` and `inline`. |
| `thumbnail`, `image` | The addresses of the small picture at the right and of the picture below. |
| `footer` | `text` and `icon`: the line below the embed. |
| `timestamp` | `true` to show the time it was sent. |

Every text and address is written in the message syntax of [Texts](../texts/index.md): it inserts the values the code that fills the embed gives (`{sender}`, `{project.url}`, which plugins name in their pages), chooses by them (`{count, plural, one {# star} other {# stars}}`), and pulls in translated texts with `{@embeds.primary.footer}`. A text that comes out empty is left out, so `""` removes a slot an embed takes from what it extends. An entry of the file changes the embed of that name slot by slot and keeps the rest, also one a plugin ships. Yui refuses to start or reload with an embed that extends no embed, extends embeds in a circle, names a colour the palette does not have or is no valid message.

Yui's own kinds take their author and footer from `messages/<locale>/embeds.yml`.

### Choosing a message's embed

Settings that take an embed, such as `embeds` of [Onboarding](../onboarding/index.md), [Tickets](../tickets/index.md) and [Rooms](../rooms/index.md), the `style` of a [panel](../panels/index.md) and the events of a [feed](../feeds/index.md#shaping-posts), take either the name of one of `style/embeds.yml` or one written in place:

```yaml
embeds:
  start: my-embed                 # one of style/embeds.yml
  end:                            # written in place, with the slots above
    extends: success
    color: "#8b5cf6"
    title: "Welcome, {member}"
    footer: { text: "" }
```

What the embed sets, itself or through one of your own it extends, is shown in place of the message's own; what it leaves unset keeps the message's texts of `messages/<locale>/`, and below them the colour, author and footer of the kind it extends. An embed written in place that names no `extends` keeps the kind the setting has by default. Its texts may insert the values the setting's guide lists, and Yui refuses a start or a reload with one that inserts any other.

Text written here is the same for everyone. To show each reader their language, reference a translated text, such as `{@onboarding.journey.end.title}`.

## commands.yml

Each command can be switched off, renamed, limited to some members and given a cooldown. What a file names replaces the default; the rest stays.

```yaml
commands:
  clear:
    enabled: true
    aliases: [clear, purge]
    requires:
      - audience: moderator
    cooldown: { enabled: true, duration: 10s }
    hide: false
```

`requires` is described in [Permissions](../permissions/index.md); `hide` leaves a command out of `/help`. A cooldown with a `group` is shared by every command of that group. Descriptions and replies are texts, in `messages/<locale>/commands.yml`.

The other files have pages of their own: [audiences.yml](../permissions/index.md), [audit.yml](../audit/index.md), [conversations.yml](../conversations/index.md).
