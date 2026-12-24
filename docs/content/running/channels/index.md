---
title: Channels
description: Declare your categories and channels in channels/, and let Yui make them, take over the ones you have and keep who may see each.
---

Discord decides who sees a channel by role, and any one role is enough. "Speaks Russian **and** uses Socialismus" is two roles, so in Discord alone it cannot open a channel. In `channels/` you declare your categories and channels, and for each the `requires:` lists that let members in, the same lists [Permissions](../permissions/index.md) uses for commands. Yui makes the channels, or takes over the ones you already have, lets in the members who pass, by the overwrite of a role where a role says the same as the entry and by a permission overwrite of their own where none does, and checks again whenever something about a member changes.

```yaml
# channels/software/socialismus.yml
categories:
  socialismus:
    order: 30
    id: socialismus                 # take over the existing category, a name of atlas/
    access:
      - level: read
        requires: [ { interests:picked: [socialismus] } ]
    channels:
      s-news:
        type: announcement
      s-help-ru:
        access:
          - level: write
            requires:
              - language: ru
              - interests:picked: [socialismus]
          - level: read
            requires: [ { audience: moderator } ]
            allow: [MESSAGE_MANAGE]
      s-voice:
        type: voice

# channels/staff.yml
categories:
  staff:
    order: 90
    access:
      - level: moderate
        requires: [ { audience: moderator } ]
    channels:
      yui-confirmations: {}
channels:
  rules:
    id: "1208892091506237502"
    access: []
```

```yaml
# authority.yml
confirmations: yui-confirmations
```

Without the folder, Yui keeps no channel.

## Categories and channels

Every file under `channels/` is read, in any folders: group them as you like. Each file has `categories:`, each with its `channels:`, and `channels:` for channels outside any category. Categories are shown by their `order`, smallest first; categories of one order follow their files and their place in them. A key is lower case letters, digits and `-`; a category's key is unique among the categories and a channel's among the channels, in all files, and a key twice stops Yui naming both files. Yui knows a channel by its key, so moving it to another category or file moves it in Discord.

Every key is also an [Atlas](../atlas/index.md) name: a category's of a category, a channel's of a channel. `audit.yml` can say `channel: audit` for a channel Yui keeps, and `confirmations` names `yui-confirmations` above.

### Taking over a channel you have

`id:` names an existing category or channel, by id or by a name of `atlas/`, for Yui to take over instead of making a new one. From then on Yui keeps it as declared: its name, topic, category and order. Where the channel has `access`, its role overwrites give way: Yui removes every role's overwrite but `@everyone`'s, and from then on only its access decides who sees it, through the overwrites Yui writes for members and for the roles that stand for its entries. Overwrites for single members stay. `id:` is read until Yui keeps the channel; afterwards Yui knows it by its key.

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

Yui keeps each channel's name, topic and category as declared, the categories in their order, and its channels in their declared order within each category. Categories and channels Yui neither made nor took over are never touched.

## Access

`access:` lists entries. Each member an entry's `requires:` lets in gets its `level`, plus what `allow` adds, minus what `deny` takes away:

| Level | Lets members |
| --- | --- |
| `read` | see the channel and read its history |
| `write` | read, send messages, react, attach files, embed links, use external emoji and stickers, send voice messages, create polls, use slash commands and apps, start and write in threads |
| `voice` | write, and connect, speak, stream and use voice activity |
| `moderate` | all of the above, and manage messages and threads, mute, deafen and move members |

`allow` and `deny` take Discord's permissions by JDA's names, such as `MESSAGE_MANAGE` or `MESSAGE_ATTACH_FILES`. A member several entries let in gets everything they allow; a permission any of them denies is denied.

Each level builds on the one before it. Where no entry is for everyone, Yui's `@everyone` overwrite only takes away seeing the channel, besides what it denied before; what a level gives a member is written on their own overwrite or their role's, which Discord applies over `@everyone`'s, so nothing a level lets is lost.

An entry without `requires:` is for everyone: it becomes the channel's `@everyone` overwrite instead of one overwrite per member, such as `- level: read` for a channel everyone may read and only some may write in. A deny entry still reaches the members it names, since a member's overwrite wins over `@everyone`'s.

A channel without `access` is kept with its category's entries. `access: []` leaves the channel's permissions to Discord, as does a category without entries. Where Yui keeps access and no entry is for everyone, `@everyone` cannot see the channel and only members who pass are let in. Yui never gives or takes a role for a channel; the roles it keeps are those of `roles/` (see [Roles](#roles)).

A `requires:` list may name any condition about the member, Yui's and plugins': `language`, `role`, `permission`, `joined`, `onboarding:verified`, `interests:picked` and the rest. Conditions about where a command runs (`scope`, `channels`, `channel-type`) mean nothing here and stop Yui at startup, as an unknown condition does, naming the path.

### Roles or members

Where a role says the same as an entry, the entry becomes that role's overwrite instead of one overwrite per member. That is the case when the entry's `requires:` is a single condition that roles stand for:

| Condition | The role that stands for it |
| --- | --- |
| `role: staff` | the role, or each role the Atlas name stands for; `role: [a, b]` asks for both, which no role says |
| `language: [en-US, de, ru]` | the roles whose `when` is `language` of some of these languages |
| `onboarding:verified: true` | the role whose `when` is the same |
| `interests:picked: [yui, templify]` | the roles whose `when` is `interests:picked` of some of these items |
| `links:linked: identica:lantern` | the roles whose `when` is `links:linked` of some of these targets |

A role of [`roles/`](#who-gets-a-role) stands for values when its `when` is that one condition. Every value must have such a role, and the role must exist in Discord; otherwise the entry stays per member. A condition listing several values is one overwrite for each value's role, since Discord lets a member in by any role they hold. An entry of several conditions, such as `[ { language: ru }, { onboarding:verified: true } ]`, asks for all of them, which no single role can say. Yui lays it over another entry where it can (see below); otherwise each member who passes gets an overwrite of their own, as does any member who passes a role's entry without holding its role. Members a role now lets in lose the overwrite Yui had written for them. An entry that denies what another role's entry allows also stays per member, because across roles Discord lets an allow win.

```yaml
access:
  - level: read
    requires: [ { language: [en-US, de, ru] } ]                    # three role overwrites
  - level: write
    requires: [ { language: de }, { interests:picked: [yui] } ]    # one overwrite per member who passes
```

An entry of two conditions is laid over an entry of one of them: in the channel below, `write` asks for `language: ru`, which `read` asks for alone and which lets members see the channel. So the role of the other condition, `verified`, gets an overwrite of what `write` gives beyond `read` (sending, reacting, threads and the rest), never seeing the channel or connecting to it. What it gives counts only for a member who sees the channel, which takes the Russian role, so a member with only `verified` sees nothing, one with only the Russian role reads, and one with both writes, as the entry says, with no overwrite per member.

```yaml
access:
  - level: read
    requires: [ { language: ru } ]                                 # the Russian role's overwrite
  - level: write
    requires: [ { language: ru }, { onboarding:verified: true } ]  # verified's overwrite: write beyond read
```

Both conditions need roles, and the entry it is laid over is written by roles. Yui lays it only where nobody gets further than their entries: no entry for everyone lets everyone see the channel, every other entry that lets members see it gives at least what the layer gives, no entry written by roles denies any of it, and the entry denies nothing itself. An entry of three or more conditions, or one that does not meet this, stays per member. Members a layer now lets in lose their own overwrite without counting against `mass-take`.

A role's overwrite is the role's, not the member's: a member who holds the role is let in whether or not the fact is theirs, such as one given the role by hand. Yui takes over the overwrite of a role it needs, whoever wrote it, and takes it away once no entry needs the role any more. Overwrites of other roles stay as they are.

Discord allows at most 100 overwrites on a channel, `@everyone`'s and Yui's own among them. When a check would leave a channel more than that, Yui changes nothing on it, keeps the access it has, and logs a warning that names the channel and the entries written per member. Make those entries ones a role stands for, or split the members over more channels.

## Roles

A role a channel's entry can stand on must exist in Discord. Declare the ones you need in `roles/`, beside `channels/`, and Yui makes them, or takes over the ones you already have, and keeps them:

```yaml
# roles/projects.yml
anvil:
  color: "#e67e22"
  mentionable: true
forgejo-theme:
  id: theme-team          # take over an existing role, by id or Atlas name
  order: 10
```

| Setting | Default | Meaning |
| --- | --- | --- |
| `id` | none | An existing role Yui takes over instead of making one, an id or an [Atlas](../atlas/index.md) name. Read until Yui keeps the role. |
| `color` | as it is | Its colour, such as `"#e67e22"`. |
| `hoist` | as it is | Whether its members are shown apart in the member list. |
| `mentionable` | as it is | Whether anyone may mention it. |
| `when` | none | Who holds the role, see [Who gets a role](#who-gets-a-role); without it, Yui never gives or takes it. |
| `permissions` | as they are | The server's permissions it gives, by JDA's names, such as `MESSAGE_SEND`; `[]` for none. Yui can give only what it has itself. |
| `order` | where it is | Where it stands among the declared roles with an `order`, smallest highest; roles of one order follow their files, then their place in them. |

A role's key is lower case letters, digits and `-`, unique across the files, and an Atlas name of a role: a condition `role: anvil` and a channel entry that stands on it all mean the role Yui keeps. Its name is a text, `<key>.name` in `messages/<locale>/roles.yml`, in Yui's own language.

Yui makes what is missing and keeps what you write of a role: its name, colour, hoist, mentionable, permissions and order. What you do not write stays as it is in Discord, so a role you hand over looks and works as before, and you may change the rest there by hand. A role Yui makes starts with its key as its name, without colour or permissions, at the bottom. The roles with an `order` are put in it in the places they hold, so the others stay where they are, and none is ever raised above Yui's own highest role: a declared role at or above it is left as it is, with a warning in the log. Roles you did not declare are never touched. A role Yui kept that left the files waits for confirmation before it is deleted, like a channel. Roles are kept before channels, so a channel's entries can stand on a role from the first start on.

### Who gets a role

A role says itself who holds it: `when` is a list of conditions, written as in `requires:`, and Yui gives the role to a member who passes all of them and takes it from one who no longer does.

```yaml
# roles/members.yml
german:
  id: "1206929557987401740"
  when: [ { language: de } ]
verified:
  when: [ { onboarding:verified: true } ]
anvil:
  when: [ { interests:picked: anvil } ]
helper:
  when:
    - language: [en-US, de]
    - onboarding:verified: true
```

A role without `when` is never given or taken by Yui, so staff roles stay in your hands.

`when` takes the conditions Yui is told about when they change: `language`, and those of plugins that keep a fact, such as `onboarding:verified` and `interests:picked`, also inside `any`, `not` and an `audience`. Another condition, such as `joined: 7d` or `role`, stops Yui at startup with its path, since nothing would tell Yui when to give the role.

Yui checks a member's roles when a fact they follow changes and when the member joins, so one who rejoins gets them back. A role you give or take by hand stays so until then, and a `when` you add reaches the members who were there before the same way. The log and Discord's audit log name the conditions, and the changes of one check are one `member.role` entry of the audit trail. While the plugin of a condition is stopped, everyone keeps the roles that follow it.

## When Yui checks again

Yui checks a member again when one of their facts changes (a language, being verified, a pick, a product), when they join, and when their roles change. It checks every member at startup, after `/yui reload`, and every `check-every` (default `1h`), which catches conditions that change with time, such as `joined: 7d`. When someone changes a kept channel's overwrites by hand, Yui puts back the ones it wrote, of members and of roles, and `@everyone`'s. Overwrites of other roles, and of members Yui did not write, stay as they are. A member who leaves loses the overwrites Yui wrote for them.

## Confirmations

Two kinds of change wait for an operator instead of happening at once:

- deleting a category or channel Yui made or took over that left the files;
- deleting a role Yui made or took over that left `roles/`;
- taking access from more members of one channel in one check than `mass-take` allows (default `10`), counting the holders of a role whose overwrite would go and who would not be let in otherwise. This guards against a file read wrong, or a plugin whose condition a channel names that has stopped: until it starts again, its condition lets nobody in.

When changes start waiting, Yui posts them in `authority.yml`'s `confirmations` channel, an Atlas name or an id, with a **Review** button. `/yui authority pending` opens the same review. It shows one change at a time: **Confirm** does it, **Decline** leaves it as it is and Yui stops keeping it, **Decide later** keeps it waiting. Who may decide is `confirmers`, a `requires:` list that defaults to operators. A change that is no longer wanted, such as a channel back in the files or a plugin started again, stops waiting by itself.

| Setting | Default | Meaning |
| --- | --- | --- |
| `confirmations` | none | Where waiting changes are posted, an Atlas name or an id; without it, only `/yui authority pending` lists them. |
| `confirmers` | `- audience: operator` | Who may confirm or decline. |
| `mass-take` | `10` | How many members may lose access to one channel in one check before it waits. A member whom a role now lets in does not count. |
| `check-every` | `1h` | How often every member is checked again. |

The settings are in `authority.yml`. The audit trail's `system` category gets `authority.channel-created`, `authority.channel-taken`, `authority.channel-deleted`, `authority.role-created`, `authority.role-taken`, `authority.role-deleted` and `authority.declined`.

## What Yui needs in Discord

The bot needs **Manage Channels** and **Manage Roles** (shown on a channel as *Manage Permissions*), and every permission a level grants: Discord lets a bot grant only what it has itself. It needs them from its role, on the whole server; **Administrator** is not needed. Yui gives itself an overwrite on each kept channel, so it can see and manage the channel after `@everyone` is shut out, and keeps there whatever an entry denies to `@everyone`.
