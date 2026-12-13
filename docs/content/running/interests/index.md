---
title: Interests
description: Ask members what they are here for in groups of items, each group asked when its conditions hold, and give them each item's role.
---

Interests asks members what they are here for. You write groups of items; each group is a question, and a member is asked a group when its conditions hold for them. The first group usually asks everyone why they came, and later groups follow from the answers: someone here for development is asked which of your software they use, and someone here only to play is not.

Interests adds a step to [Onboarding](../onboarding/index.md), after the languages: a page for each group shown to the member, in order, with Back and Next between them and Done on the last. Each pick is saved as it is made, so a group that follows from it appears or drops out at once. Later, `/interests` shows what they picked in each group and lets them change one.

## Groups

Each file of `plugins/interests/groups/` is a group, named by the file:

```yaml
# plugins/interests/groups/reasons.yml
order: 10
min: 1
items:
  development: {}
  administration: {}
  playing: {}
```

```yaml
# plugins/interests/groups/software.yml
order: 20
requires:
  - interests:picked: [development, administration]
items:
  yui:
    role: yui
    link: https://github.com/whereareiam/Yui
  templify:
    role: "123456789012345679"
```

| Setting | Meaning |
| --- | --- |
| `order` | where the group is asked among the others, lowest first; groups of the same order follow their files' names |
| `requires` | who is asked the group, a [requires list](../permissions/index.md) of any member conditions; without one, everyone |
| `min` | how many items a member must pick before Next or Done goes on; 0 without it |
| `max` | how many items a member may pick at most; all of them without it |
| `items` | the items, at most 25, in the order they are offered |
| `items.<id>.role` | the role a member holds while the item is picked, an [Atlas](../atlas/index.md) name or its id, or the key of a role Yui keeps in [`roles/`](../channels/index.md#roles); without one, picking it gives no role |
| `items.<id>.link` | where the item lives, linked in `/interests` |

An item without a role in Discord yet can have one declared in `roles/`, so its channels' access stands on the role instead of an overwrite per member. An item's id is unique across all groups, and ids are made of lower-case letters, digits and `-`. Without `groups/`, the step is skipped and `/interests` shows nothing.

A group's `requires` may use what was picked in earlier groups, with `interests:picked`, or anything else Yui knows of a member: a language they speak, a role, how long they have been here. When a group stops being shown to a member, because they unpicked what it follows from or a language they spoke changed, their picks in it are kept but count as not picked: their roles go and `interests:picked` no longer holds for them. Once the group is shown again, the picks count again.

## Conditions

`interests:picked: [development, yui]` holds when the member picked one of the listed items in a group shown to them. Use it in any requires list: a command's, a group's, or a channel's in [`channels/`](../channels/index.md), so that a member who is only here for development sees the development channels and nothing else.

## Texts

A group's question and its items' names are texts, so they read in each member's language:

```yaml
# plugins/interests/messages/en-US/groups/software.yml
title: "Which of our software do you use?"
description: "Each one opens its support channels."
items:
  yui:
    name: "Yui"
    description: "A Discord bot with plugins"
```

Without a title, the page shows the group's id; without an item's name, its id; without a description, none. `messages/<locale>/journey.yml` holds what a page adds, the least a member must pick, and `commands.yml` the texts of `/interests`. The buttons under a page are Yui's, in its `dialogs.yml`.

## Members who were there before

```yaml
# plugins/interests/settings.yml
earlier-members: ask-once
```

`ask-once` asks each verified member who was never asked the groups once, at the first start of Yui that finds them: Onboarding opens its conversation with them and shows only Interests' pages, and they stay verified. Members who went through onboarding with the groups count as asked. `leave`, without the file, leaves them to `/interests`. To try the groups yourself first, start with `leave` and use `/yui clear` on yourself or `/interests`; set `ask-once` when you are ready.

## The command

`/interests` shows what the member picked in each group shown to them, with a menu to change a group; the group's page replaces the overview, saves each pick at once, and Done returns to it with what changed. By default it needs `audience: onboarding:verified`; change it in `plugins/interests/commands.yml`.

A member who leaves and rejoins gets the roles of their picks back; `/yui clear` forgets their picks.

## Picking through Assistant

An agent of [Assistant](../assistant/index.md) that names `interests:pick` in its `tools` changes a member's picks when they ask it to, such as "add me to the Yui group":

```yaml
# plugins/assistant/agents/server.yml
helper:
  mode: help
  tools: [interests:pick]
```

It changes only the picks of the member whose message it answers, in one group shown to them, as their own pick in `/interests` would: the group's `min` and `max` hold, an item of a group not shown to them is refused, and their roles follow. The agent says what it will add and remove and acts only once the member says yes; it then tells them what changed, or why nothing did. Interests works without Assistant; with it installed, it offers this tool. Assistant installed or switched on while Interests runs offers it after `/yui plugin reload interests`.
