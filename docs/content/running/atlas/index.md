---
title: Atlas
description: Name your server's roles, channels and categories once in atlas/, and use the names in every other file.
---

Every file that means a role, a channel, a category, a user or an emoji can write a name instead of the id. The names are given once, in `atlas/`, so the ids live in one place and the other files read like the server:

```yaml
# atlas/community.yml
verified:
  role: "856952987896774696"
russian:
  role: "1206929308355137597"
rules:
  channel: "1208892091506237502"

# atlas/software.yml
socialismus:
  role: "1206953855913300041"
  category: "1389597327718875196"
  channels: ["1368882378465873990", "1389597515124441168"]

# atlas/staff.yml
staff:
  roles: ["1210216071173378118", "1209471775805800478"]
conversations:
  categories: ["1369328218833817830", "1369328221912305725", "1369328224525353206"]
```

```yaml
# languages.yml
ru:
  role: russian
# plugins/onboarding/settings.yml
verified-role: verified
# conversations.yml
types:
  channel:
    categories: conversations
# commands.yml
commands:
  clear:
    requires:
      - role: staff
```

## Files

Every file under `atlas/` is read, in any folders: group them as you like. Each file holds names; each name says what it is per kind, as one id (`role`, `channel`, `category`, `user`, `emoji`) or several (`roles`, `channels`, `categories`, `users`, `emojis`). One name may stand for things of several kinds, such as a product's role, category and channels. A name is lower case letters, digits and `-`, and is written in one file only: a name in two files stops Yui, naming both.

Plugins may add kinds of their own, written the same way under the names their guide gives.

The keys of [`channels/`](../channels/index.md) and `roles/` are names too: a category's key names that category, a channel's that channel, and a role's that role, the one Yui made or took over for it. A key Yui is still to make stands for nothing yet, and one that takes over (`id:`) stands for what it takes over until Yui keeps it.

## Using a name

A setting's kind says where its name is looked up: `verified-role: verified` takes the role of `verified`, `categories: conversations` the categories of `conversations`. An id still works anywhere a name does.

- A setting of one thing, such as `verified-role` or an audit category's `channel`, refuses a name that stands for several.
- A list, such as `categories` or `staff`, takes every id of each name.
- In a `requires:` list, `role: staff` holds when the member has any role of `staff`, and `user:` and `channels:` read names the same way.

A name Atlas does not know, or one without the kind a setting needs, stops Yui at startup, or `/yui reload`, with the file and the path of the setting.

## Checking

Once Yui is connected, it checks every id of `atlas/` against the server and logs the ones that are no longer there, or not of the kind written, with the file and the name. `/yui atlas roles` lists every name with a role and what Discord calls it now, so a role renamed or deleted in Discord shows; `/yui atlas` alone counts the names of each kind.
