---
title: Channels
description: Declare your categories and channels in channels.yml, and let Yui make them and keep who may see each.
---

Discord decides who sees a channel by role, and any one role is enough. "Speaks Russian **and** uses Socialismus" is two roles, so in Discord alone it cannot open a channel. In `channels.yml` you declare your categories and channels, and for each the `requires:` lists that let members in, the same lists [Permissions](../permissions/index.md) uses for commands. Yui makes the channels, gives each member who passes a permission overwrite of their own, and checks again whenever something about a member changes.

```yaml
# channels.yml
confirmations: yui-confirmations
categories:
  staff:
    access:
      - level: moderate
        requires: [ { audience: moderator } ]
    channels:
      yui-confirmations: {}
  socialismus:
    access:
      - level: read
        requires: [ { arcadeya-products:owns: [socialismus] } ]
    channels:
      s-news:
        type: announcement
      s-help-ru:
        access:
          - level: write
            requires:
              - language: ru
              - arcadeya-products:owns: [socialismus]
          - level: read
            requires: [ { audience: moderator } ]
            allow: [MESSAGE_MANAGE]
      s-voice:
        type: voice
channels:
  rules:
    access: []
```

Without the file, Yui keeps no channel.

## Categories and channels

`categories:` lists the categories in the order Discord shows them, each with its `channels:`; `channels:` at the top lists channels outside any category. A key is lower case letters, digits and `-`, and a channel's key is unique in the whole file. Yui knows a channel by its key, so moving it to another category in the file moves it in Discord.

A channel's `type` is `text` (the default), `announcement`, `forum`, `voice` or `stage`. Discord cannot change a channel's type: a new type makes a new channel, and the old one waits for confirmation to be deleted.

A channel's name is its key unless you name it, and its topic is empty unless you write one. Both are texts, in Yui's own language (`locale` in `settings.yml`), because Discord shows one name to everyone:

```yaml
# messages/ru/channels.yml
categories:
  socialismus:
    name: "🔴 Socialismus"
channels:
  s-help-ru:
    name: "помощь"
    topic: "Вопросы о Socialismus на русском"
```

Yui keeps each channel's name, topic and category as declared, the categories in the file's order, and its channels in the file's order within each category. Categories and channels Yui did not make are never touched.

## Access

`access:` lists entries. Each member an entry's `requires:` lets in gets its `level`, plus what `allow` adds, minus what `deny` takes away:

| Level | Lets members |
| --- | --- |
| `read` | see the channel and read its history |
| `write` | read, send messages, react, attach files, embed links, use external emoji, start and write in threads |
| `voice` | see, connect, speak, stream, use voice activity, and write in the channel's chat |
| `moderate` | all of the above, and manage messages and threads, mute, deafen and move members |

`allow` and `deny` take Discord's permissions by JDA's names, such as `MESSAGE_MANAGE` or `MESSAGE_ATTACH_FILES`. A member several entries let in gets everything they allow; a permission any of them denies is denied.

An entry without `requires:` is for everyone: it becomes the channel's `@everyone` overwrite instead of one overwrite per member, such as `- level: read` for a channel everyone may read and only some may write in. A deny entry still reaches the members it names, since a member's overwrite wins over `@everyone`'s.

A channel without `access` is kept with its category's entries. `access: []` leaves the channel's permissions to Discord, as does a category without entries. Where Yui keeps access and no entry is for everyone, `@everyone` cannot see the channel and only members who pass get an overwrite. No role is made, so nothing shows on members' profiles. Roles that follow facts, such as a language's role from `languages.yml`, stay as they are.

A `requires:` list may name any condition about the member, Yui's and plugins': `language`, `role`, `permission`, `joined`, `onboarding:verified`, `arcadeya-products:owns` and the rest. Conditions about where a command runs (`scope`, `channels`, `channel-type`) mean nothing here and stop Yui at startup, as an unknown condition does, naming the path.

## When Yui checks again

Yui checks a member again when one of their facts changes (a language, being verified, a pick, a product), when they join, and when their roles change. It checks every member at startup, after `/yui reload`, and every `check-every` (default `1h`), which catches conditions that change with time, such as `joined: 7d`. When someone changes a kept channel's overwrites by hand, Yui puts back the ones it wrote and `@everyone`'s. Overwrites for roles, and for members Yui did not write, stay as they are. A member who leaves loses the overwrites Yui wrote for them.

## Confirmations

Two kinds of change wait for an operator instead of happening at once:

- deleting a category or channel Yui made that left the file;
- taking access from more members of one channel in one check than `mass-take` allows (default `10`). This guards against a file read wrong, or a plugin whose condition a channel names that has stopped: until it starts again, its condition lets nobody in.

When changes start waiting, Yui posts them in the `confirmations` channel, a channel's id or a key of the file, with a **Review** button. `/yui authority pending` opens the same review. It shows one change at a time: **Confirm** does it, **Decline** leaves it as it is and Yui stops keeping it, **Decide later** keeps it waiting. Who may decide is `confirmers`, a `requires:` list that defaults to operators. A change that is no longer wanted, such as a channel back in the file or a plugin started again, stops waiting by itself.

| Setting | Default | Meaning |
| --- | --- | --- |
| `confirmations` | none | Where waiting changes are posted; without it, only `/yui authority pending` lists them. |
| `confirmers` | `- audience: operator` | Who may confirm or decline. |
| `mass-take` | `10` | How many members may lose access to one channel in one check before it waits. |
| `check-every` | `1h` | How often every member is checked again. |

The audit trail's `system` category gets `authority.channel-created`, `authority.channel-deleted` and `authority.declined`.

## What Yui needs in Discord

The bot needs **Manage Channels** and **Manage Roles** (shown on a channel as *Manage Permissions*), and every permission a level grants: Discord lets a bot grant only what it has itself. Yui gives itself an overwrite on each kept channel, so it can see and manage the channel after `@everyone` is shut out.
