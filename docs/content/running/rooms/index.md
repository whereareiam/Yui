---
title: Rooms
description: Let members open voice channels of their own, decide who may join, and run them from a panel.
---

Rooms gives members voice channels of their own. A member joins a door, a voice channel you set up, and Yui opens a room for them and moves them in; `/room` does the same from any text channel. The room's owner runs it from a panel Yui pins in the room's chat: its name and limit, who may join, invites, kicks, a lock, handing it over and presets. A room closes once it has stood empty for a while, and it survives a restart of Yui.

A room is a voice [conversation](../conversations/index.md) of its owner: Yui makes its channel, keeps who may join through [Authority](../channels/index.md), closes it once it stood empty and takes it up after a restart, as for any temporary voice channel of `conversations.yml`. Rooms adds what makes it a room: the doors, the owner's setup and presets, and the panel.

## Setting it up

Make a category for rooms and a voice channel to serve as the door, such as `➕ New room`, and name both in `rooms.yml`, by their [Atlas](../atlas/index.md) names or ids. Every room opens in `category`, whether it was opened through a door, `/room` or `rooms:open`, and only those who see the category see it; whom the category's `access` gives `moderate` moderate every room.

The door may sit in any category, such as right below your main voice channel, while the rooms open in their own. Here the door `new-room` is in your main category and every room opens in `rooms`:

```text
MAIN
  🔊 Lounge
  🔊 ➕ New room    ← the door
ROOMS
  🔊 Room · Mira    ← rooms open here
```

```yaml
# plugins/rooms/rooms.yml
doors: [new-room]
category: rooms
defaults:
  limit: 0
  leaving: pass-on
waits:
  answer: 2m
presets: 5
embeds:
  panel: primary
```

| Setting | Means | Default |
| --- | --- | --- |
| `doors` | The voice channels that open a room for whoever joins them, by [Atlas](../atlas/index.md) name or id. A door may sit in any category. | none |
| `category` | Where every room opens, through a door, `/room` or `rooms:open`, by Atlas name or id. | the category of the door the room was opened through, and for `/room` and `rooms:open` the first door's; without a door, `defaults.voice.categories` of `conversations.yml` |
| `defaults.limit` | The member limit of a member's first room; `0` for none. | `0` |
| `defaults.leaving` | What happens to a room when its owner leaves and others stay, until the owner picks otherwise: `keep`, `pass-on`, `close` or `ask`. | `pass-on` |
| `waits.answer` | How long Yui waits for an owner it asked; then `defaults.leaving` applies. | `2m` |
| `presets` | How many presets a member keeps; `0` hides presets. | `5` |
| `embeds.panel` | The embed of a room's panel, by name or [written in place](../configuration/index.md#choosing-a-messages-embed). It may insert `{name}`, `{owner}`, `{limit}`, `{admission}` and `{leaving}`. | `primary` |

Without `category`, a room opened through a door opens in that door's category, so the door then belongs in the category meant for rooms.

Since rooms are voice conversations, [`conversations.yml`](../conversations/index.md) has a say too:

- `types.voice.enabled` must stay `true`, or no room opens.
- `defaults.voice.empty` is how long an empty room is kept before it closes, `1m` by default. A new room gets as long for its owner to join; `/room` tells them how long. Without it, rooms never close on their own.
- `defaults.staff` see and may join every room, as every conversation.
- `defaults.transcript` decides where the messages of a room's chat go when it closes.

Rooms decides the rest for its rooms: a room never closes while someone is in it, whatever `close.idle` and `close.after` say, and a member owns one room at a time, with no wait between two, whatever `limit` says.

In the rooms' category Yui needs **Manage Channels**, **Manage Permissions**, **Move Members**, **View Channel**, **Connect**, **Send Messages** and **Manage Messages**, the last to pin the panel.

## A room

A room is called `Room · Mira` after its owner until they name it: the owner changes what follows the dot. The words before it are the text `name` of `messages/<locale>/rooms.yml`, in the server's language. Rooms' texts are in four files: `rooms.yml` for names, rules, opening a room and what Yui writes in a room's chat, `panel.yml` for the panel and presets, `settings.yml` for the Settings dialog, and `actions.yml` for the labels of Rooms' actions, the panel's buttons and menus among them.

```yaml
# plugins/rooms/messages/de/rooms.yml
name: "Raum · {name}"
```

A member owns one room at a time. Joining a door again, or `/room`, takes them to the one they have. Bots in a room do not count as members, so a room with only a bot left in it closes.

## A button that opens a room

Rooms offers the action `rooms:open` for [buttons of panels](../panels/index.md#buttons). Pressing it does what `/room` does: a member who owns a room sees its panel, in a reply only they see; anyone else gets a room opened from their last setup, or from the preset its `with:` names. It is labelled **Create a room**, the text `open.label` of `messages/<locale>/actions.yml`.

```yaml
# panels/lobby.yml
lobby:
  channel: lobby
  buttons:
    - action: rooms:open
```

## The panel

The panel is one of Yui's [panels](../panels/index.md), pinned in the room's chat, and shows the room's setup in the server's language. Its buttons and menus set off Rooms' actions, each labelled by its text in `actions.yml`. Everyone in the room sees it; only the owner may use it, and anyone else is told who owns the room. `/room` shows the owner the same panel privately, wherever they are.

| Control | Action | Does |
| --- | --- | --- |
| **Settings** | `rooms:settings` | Opens a dialog only the owner sees: name and limit, who may join, the roles or languages, whether others see the room, and what happens when the owner leaves; then a preview and **Apply to the room**. |
| **Lock** / **Unlock** | `rooms:lock` | Nobody new may join, except invited members. Those already in stay. |
| **Invite members** | `rooms:invite` | Picks members who may join whatever the rule. Yui mentions them in the room's chat, which they can now see, so Discord tells them. |
| **Kick and keep out** | `rooms:kick` | Picks members to move out and keep out while the room lives. Inviting them again lets them back. |
| **Hand over to** | `rooms:hand-over` | Picks the new owner, who must not own a room already. The old owner stays invited. |
| **Presets** | `rooms:preset` | Loads one of the owner's presets into the room, saves the current setup under a name the owner types in a form, or shows a menu that deletes one. |

Each change of a room's setup is also kept as the owner's last setup, which their next room opens with. `/room preset: Ranked` opens a room with a preset, or loads it into the room they have.

## Who may join

The owner picks one rule at a time; they and the members they invite may always join.

| Rule | Who may join |
| --- | --- |
| Everyone | Every member who sees the category. |
| Members with a role | Members who hold one of the roles picked. The owner picks among the roles they hold. |
| Members who speak | Members who speak one of the languages picked, as their profile says. |
| Only invited members | Nobody else. |

The owner and invited members are the people of the room's conversation, so Yui lets them in itself; the rule, kicks and whether others see the room are its access entries. Authority keeps the room as it keeps the channels of `channels/`: a role that says the same as an entry gets an overwrite, any other member let in gets one of their own, so any language works, with or without a role in `languages.yml`, and nobody else can join.

A room never lets anyone further than its category does. Who sees the category is what its `access` in `channels/` says, or Discord's own permissions where Yui does not keep it; who does not see it neither sees nor joins a room in it, whatever the rule, unless the owner invites them. An open room changes with the category's `access` on `/yui reload`. Yui checks members again when a fact about them changes, such as a language they add to their profile, when their roles change, and every hour.

A room not open to everyone is seen by members who may not join, who can then ask to be invited, unless the owner hides it. A kicked member is denied joining, and seeing a hidden room. A locked room lets in only its owner and invited members.

## When the owner leaves

A room lives while anyone is in it. When its owner leaves and others stay, what happens is the owner's choice in Settings, starting from `defaults.leaving` in `rooms.yml`:

- **Keep it mine**: the room stays theirs, and they can come back to it.
- **Pass it to whoever is in it longest**.
- **Pass it to** a member in the room; when they are not in it, the room passes on.
- **Close it for everyone**.
- **Ask me when I leave**: Yui asks in the room's chat, mentioning the owner, with **Keep it mine**, **Pass it on**, **Close it**, and a **Pass it to…** menu of the members in the room who own none, in the order they came. Only the owner may answer. After `waits.answer` without an answer, `defaults.leaving` applies, and when that is `ask` too, the room passes on. Coming back calls the question off. The question and its time outlive a restart.

A room passes only to a member who owns no room; when there is none, it stays the owner's. A member picked in **Pass it to…** who has left by then has the room pass on. The owner can also use **Hand over to** on the panel at any time.

## Restarts and empty rooms

Yui keeps each room's conversation with its owner and invited members, and Rooms keeps its setup, kicks and lock. After a restart Rooms takes its rooms up again: a room whose channel was deleted is forgotten, the panel is kept again, and an owner who left while Yui was away is handled as if they had just left. An empty room closes after `defaults.voice.empty`; the wait outlives a restart. Deleting a room's channel by hand closes it.

`/room` is open to every member in the server by default; change it in `plugins/rooms/commands.yml`.
