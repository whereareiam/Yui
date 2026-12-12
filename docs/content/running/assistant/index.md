---
title: Assistant
description: AI agents that answer in help channels from given knowledge and talk in chat channels.
---

Assistant puts AI agents into your server. A **help** agent answers every new post or question in its channels, from what it was given to know (your docs, your source code, your own notes), and then answers the follow-ups of whoever asked. A **chat** agent talks in chat channels when its **triggers** hold, by default when someone mentions Yui or replies to her, and keeps listening to that channel for a few minutes afterwards, answering only what is meant for it. Agents are built on [Parley](https://github.com/whereareiam/parley).

## Providers and chains

`plugins/assistant/settings.yml` names the AI providers and the **chains** of their models that agents ask. When a model fails, the next one of its chain answers: a provider that is down is skipped for a minute, one whose balance ran out for half an hour, one that refuses the key until `/yui reload`.

```yaml
# plugins/assistant/settings.yml
providers:
  claude:
    protocol: anthropic
    key: "${CLAUDE_KEY}"
  willow:
    protocol: openai
    url: https://api.hiwillow.tech/v1
    key: "${WILLOW_KEY}"

chains:
  smart: [claude/claude-opus-5-5, willow/gpt-6.2-sol]
  cheap: [willow/glm-5.4, claude/claude-haiku-5-5]
```

| Setting | Means | Default |
| --- | --- | --- |
| `providers.<name>.protocol` | The protocol its API speaks: `anthropic` for the Claude API, `openai` for OpenAI and every API compatible with it. | needed |
| `providers.<name>.url` | The API's address, when not the protocol's own. | the protocol's |
| `providers.<name>.key` | The API key, always as `"${VARIABLE}"`, an environment variable Yui reads; never the key itself. | needed |
| `providers.<name>.timeout`, `max-tokens` | How long one answer may take, and how long it may be. | `2m`, `4096` |
| `providers.<name>.balance-markers` | Words in the provider's errors that mean its balance ran out, when it words that its own way. | none |
| `chains.<name>` | Models written `provider/model`, asked in order. | needed |
| `health.down`, `rate-limited`, `out-of-balance` | How long a failed provider or model is skipped. | `1m`, `1m`, `30m` |

Without providers, no agent answers.

## Agents

`plugins/assistant/agents.yml` holds the agents by name. A name is made of lower-case letters, digits and `-`.

```yaml
# plugins/assistant/agents.yml
helper:
  mode: help
  channels: ["123456789012345680"]
  chain: smart
  instructions: |
    You are Yui, the helper of this server. Answer questions about Yui from your knowledge, in the language of the question.
  knowledge:
    sources:
      - name: yui
        git: https://github.com/whereareiam/Yui
        ref: dev
        include: ["docs/**", "README.md"]
      - name: notes
        files: notes/helper
    prompt-files: [notes/AGENT.md]
    refresh: 1d

chatty:
  mode: chat
  channels: ["123456789012345681"]
  chain: cheap
  triggers:
    - any:
        - assistant:mention:
        - assistant:reply:
        - assistant:words: [yui, юи]
  instructions: |
    You are Yui, a friendly member of this server who likes to chat. Keep answers short.
  standing:
    bands:
      - { name: angry, up-to: -60, instruction: "Be curt and visibly annoyed, but never insulting." }
      - { name: cold, up-to: -20, instruction: "Be cool and short." }
      - { name: neutral, up-to: 19, instruction: "Be friendly." }
      - { name: warm, up-to: 100, instruction: "Be warm and a little playful." }
```

| Setting | Means | Default |
| --- | --- | --- |
| `mode` | `help`: answers every new post or message in its channels and the asker's follow-ups. `chat`: answers when its triggers hold, then listens. | `chat` |
| `channels` | The channels, by id: text channels, or forums whose posts it answers. A chat agent also talks in their threads. | none |
| `chain` | The chain of `settings.yml` it asks. | needed |
| `scope` | Whose history it sees: `thread` (the post or channel the message is in), `channel` (everyone in the channel), `member` (the member's own talk with it, wherever). | `thread` for help, `channel` for chat |
| `instructions` | Who it is and how it answers. | none |
| `history` | The most earlier messages it reads. | `30` |
| `triggers` | Conditions that make a chat agent answer; see below. | a mention or a reply |
| `listen` | How long a chat agent keeps listening to a channel after it was addressed there. | `3m` |
| `standing` | How it regards each member; see below. | none |
| `knowledge` | What it knows; see below. | none |

The first agent of the file that answers a message wins. Bots' and webhooks' messages are never answered, and an answer pings nobody.

### Triggers

`triggers` is a list of conditions, like any `requires:` of Yui: all must hold, and `any:` holds when one does. Besides Yui's conditions about the member who wrote (`role`, `permission`, `audience`, ...) and Conditia's `chance`, `time` and `date`, these are about the message:

| Condition | Holds when the message | Example |
| --- | --- | --- |
| `assistant:mention` | mentions Yui | `assistant:mention:` |
| `assistant:reply` | replies to a message of Yui | `assistant:reply:` |
| `assistant:words` | names one of the words as a word of its own, in any case | `assistant:words: [yui, юи]` |
| `assistant:pattern` | contains a match of the regular expression | `assistant:pattern: "(?i)\\bbot\\b"` |
| `assistant:quiet` | comes after the channel was quiet at least that long | `assistant:quiet: 10m` |

```yaml
triggers:
  - any:
      - assistant:mention:
      - assistant:words: [yui]
      - [assistant:pattern: "\\?$", assistant:quiet: 30m, chance: 0.5]
  - not: { role: ["123456789012345690"] }
```

Here a mention, the word *yui*, or, half the time, a question after half an hour of quiet wakes the agent, except for members with the muted role. An unknown condition stops the plugin with the path `agents.<name>.triggers`.

### Standing

With `standing`, an agent regards each member by points between `lowest` and `highest` (`-100` and `100`). With each answer it notes how the member's message came across, by at most `max-delta` (`5`) either way, and the band the points fall in sets its tone towards them. A band holds the points up to and including its `up-to`, and the bands must reach `highest`. Points are kept per agent in the table `assistant_standing`.

### Knowledge

With `knowledge`, an agent reads a prepared folder, its **sandbox**, with tools that list, search and read files there; it never reaches anything outside it, and nothing is fetched while it answers. The sandbox is in `plugins/assistant/sandbox/<agent>/` and is filled from its `sources`:

- `git` and `ref`: a repository at a branch or tag, without its history. A private repository needs `token: "${VARIABLE}"`.
- `files`: a folder in `plugins/assistant/`, such as `notes/helper`, for notes and instructions meant for the agent alone.

`include` keeps only the files its patterns match (every file without it). `prompt-files` are put into the agent's instructions whole, such as a page of its own rules. The sandbox is filled once when the agent first starts, again every `refresh` if given, and on `/assistant sync <agent>`. While it is filled anew the agent keeps reading the old one, and when a source fails, the old one stays.

## When no model can answer

When every model of its chain failed, an addressed agent says in the member's language that it cannot answer right now (`messages/<locale>/assistant.yml`); a listening one stays silent. The log names each model and why it failed.

## /assistant sync

`/assistant sync <agent>` fills an agent's knowledge anew and says when it is done. By default it needs `audience: operator`; change it in `plugins/assistant/commands.yml`.
