---
title: Assistant
description: AI agents that answer in help channels from given knowledge and talk in chat channels.
---

Assistant puts AI agents into your server. Every agent answers when its **triggers** hold, by default when someone mentions Yui or replies to her, and it can **consider** messages that name her, which may be said to her or only be about her. A **help** agent also answers the other messages in its channels that ask for help with its topics, from what it was given to know (your docs, your source code, your own notes), and leaves chat, thanks and remarks to others alone; a cheap judge can tell them apart before the agent answers. A **chat** agent talks in chat channels and, once triggered, keeps listening to that channel for a few minutes afterwards, answering only what is meant for it, which a cheap judge can decide before the agent answers. Agents are built on [Parley](https://github.com/whereareiam/parley).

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
  smart: [claude/claude-opus-5-6, willow/gpt-6.2-sol]
  cheap: [willow/glm-5.4, claude/claude-haiku-5-5]
```

| Setting | Means | Default |
| --- | --- | --- |
| `providers.<name>.protocol` | The protocol its API speaks: `anthropic` for the Claude API, `openai` for OpenAI and every API compatible with it, `typesafe` for TypeSafe's judges ([Judging while listening](#judging-while-listening)). | needed |
| `providers.<name>.url` | The API's address, when not the protocol's own. | the protocol's |
| `providers.<name>.key` | The API key, always as `"${VARIABLE}"`, an environment variable Yui reads; never the key itself. | needed |
| `providers.<name>.timeout`, `max-tokens` | How long one answer may take, and how long it may be. | `2m`, `4096` |
| `providers.<name>.balance-markers` | Words in the provider's errors that mean its balance ran out, when it words that its own way. | none |
| `chains.<name>` | Models written `provider/model`, asked in order; or each as a `model` with its `thinking`: [How far a model thinks](#how-far-a-model-thinks). | needed |
| `judges.<name>` | A judge that decides what an agent answers of the messages that did not trigger it: `model`, a model of a `typesafe` provider written `provider/model`, or `chain`, a chain asked for yes or no. See [Judging while listening](#judging-while-listening) and [Judging help requests](#judging-help-requests). | none |
| `health.down`, `rate-limited`, `out-of-balance` | How long a failed provider or model is skipped. | `1m`, `1m`, `30m` |

Without providers, no agent answers.

### How far a model thinks

Some models think before they answer, which makes an answer better, slower and more expensive. Each model of a chain says how far it may, so the same model can answer quickly in one chain and think in another:

```yaml
chains:
  chat:
    - model: claude/claude-haiku-5-5
      thinking: off
  help:
    - model: claude/claude-haiku-5-5
      thinking: medium
    - model: claude/claude-opus-5-6
      thinking: { effort: low, room: 8192 }
```

| Setting | Means | Default |
| --- | --- | --- |
| `thinking`, or `effort` in it | `off`, or `low`, `medium`, `high`, `xhigh`, `max`: the model decides for each message whether to think and how long, more readily the higher the effort. | `default`: as the model does by itself |
| `room` | How many tokens it may think, on top of the answer's length (an agent's `max-reply` stays the answer's own). A model that does not think by itself can use the room for a longer answer, so write `off` for it. | `4096` |

Not every model takes every effort, and one that does not refuses each message, which Yui's log names. Claude Opus 5.6 and Sonnet 5.6 always think, so they take no `off`; Claude Haiku 5.5 takes them all, but thinks unless told `off`. A model of an `openai` provider decides for itself and takes no `thinking`.

## Agents

The files in `plugins/assistant/agents/` hold the agents by name, one file or several (`agents/help.yml`, `agents/chat.yml`), in subfolders too. A name is made of lower-case letters, digits and `-`, and is taken once across all the files. Agents stand in the order of the files' paths, then of each file; where two could answer a message, the first does.

```yaml
# plugins/assistant/agents/server.yml
helper:
  mode: help
  channels: [help]
  chain: smart
  persona: yui
  instructions: |
    You help members with questions about Yui. Answer from your knowledge.
  tools: [assistant:member_info, assistant:now]
  staff:
    role: support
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
  channels: [chat]
  chain: cheap
  persona: yui
  history-age: 30m
  tools: [assistant:roll, assistant:pick, assistant:now, assistant:react]
  memory:
    notes: 10
  behaviour:
    - when: [joined: {within: 7d}]
      say: "They are new here; be extra welcoming and offer help."
    - when: [time: {from: "23:00", to: "06:00"}]
      say: "It is late; you are a little sleepy and soft-spoken." 
  considers:
    - assistant:words: [yui, юи]
  instructions: |
    You like to chat. Keep answers short.
  standing:
    judge: jev
    bands:
      - { name: angry, up-to: -60, instruction: "Be curt and visibly annoyed, but never insulting." }
      - { name: cold, up-to: -20, instruction: "Be cool and short." }
      - { name: neutral, up-to: 19, instruction: "Be friendly." }
      - { name: warm, up-to: 100, instruction: "Be warm and a little playful." }
    grudges:
      fade: 5
      forgiven: cold
      forgive-every: 1d
    alert:
      band: angry
      roles: [admins]
```

| Setting | Means | Default |
| --- | --- | --- |
| `mode` | `help`: answers when its triggers hold, and the other messages in its channels that ask for help with its topics. `chat`: answers when its triggers hold, then listens. | `chat` |
| `channels` | The channels, as [Atlas](../atlas/index.md) names or ids: text channels, or forums whose posts it answers. It also speaks in their threads. | none |
| `chain` | The chain of `settings.yml` it asks. | needed |
| `scope` | Whose history it sees: `thread` (the post or channel the message is in), `channel` (everyone in the channel), `member` (the member's own talk with it, wherever). | `thread` for help, `channel` for chat |
| `persona` | The persona whose file in `personas/` its instructions start with, after the house rules. | none |
| `instructions` | Its own job, after the house rules and the persona. | none |
| `behaviour` | Paragraphs that join its instructions while their conditions hold; see below. | none |
| `tools` | The general tools it may call; see below. | none |
| `emojis` | Which of the server's own emojis it may write, as `:name:`, which becomes the emoji, animated ones included: `include` (only these names), `exclude` (never these) and `describe` (what one shows, told to it beside its name). At most 50 are told. A name it does not know, and anything in code, stays as written. | every emoji of the server |
| `memory.notes` | It keeps short notes about members and reads this many of a member's latest. | off |
| `limits` | `cooldown` between a member's questions; answers a day `per-member` and `per-agent`; tokens a day `tokens-per-member` and `tokens-per-agent`, those read from the provider's cache counting a tenth. A day starts with the first use and is kept over restarts. | `5s`, `100`, `5000`, `50000`, `2000000` |
| `staff.role` | A help agent offers a button that calls this role, an Atlas name or an id, when its knowledge does not cover a question. | off |
| `read-files` | It reads `.txt` and `.log` files up to 200 KB attached to a message, such as crash logs. | `true` |
| `topics` | What it helps with; it declines what lies outside them, and whole programs or homework. A help agent's `request-judge` asks about them. | none |
| `max-reply` | The most tokens one of its answers may have, however it is asked. | `400` chat, `1500` help |
| `history` | The most earlier messages it reads. | `30` |
| `history-age` | How old an earlier message may be for it to read it, such as `15m`: it then reads the messages of the last 15 minutes, at most `history` of them, so a greeting in a quiet channel is not answered with a topic from hours earlier. The message it answers is always read. It holds for every `scope`. A reply always shows whom it replies to and the first 200 characters of what they said, however old that message is, so a reply to the agent after hours still carries what it said. | any age |
| `triggers` | Conditions that make the agent answer, whatever its mode; see below. | a mention or a reply |
| `considers` | Conditions that make the agent consider a message that did not trigger it, such as one with its name; see [Being talked about](#being-talked-about). | none |
| `commands` | It knows Yui's commands, as `/help` lists them; see [Commands](#commands). | `true` |
| `listen` | How long a chat agent keeps listening to a channel after it was addressed there. | `3m` |
| `listen-judge` | A judge of `settings.yml` that decides, while a chat agent listens, which messages are meant for it; see [Judging while listening](#judging-while-listening). | off |
| `request-judge` | A judge of `settings.yml` that decides which messages that did not trigger a help agent ask for help with its topics; see [Judging help requests](#judging-help-requests). | off |
| `standing` | How it regards each member; see below. | none |
| `knowledge` | What it knows; see below. | none |

An agent reads a reply with a note, on a line of its own in square brackets, of whom it replies to and an excerpt of what they said, and a forwarded message with a note of what it forwards (its text, or else its embeds' title and description); mentions in such text are written out. A note is about the message, not part of what its author wrote, and the agent's own messages carry none, so it has no note of its own to copy into an answer. A message with nothing to read, such as a bare image, is left out. The first agent of the file that answers a message wins. Bots' and webhooks' messages are never answered, and an answer pings nobody: `@everyone`, `@here` and mention codes in an answer are written out as plain text.

### Instructions in layers

An agent's instructions are built in layers, so its character is written once and every agent keeps the server's rules:

1. **House rules**, `plugins/assistant/rules.md`, for every agent. Without the file, Assistant's own apply: never say which AI model or company runs it (it is this server's own, and may say it is an AI), answer in the language of the message or else the member's primary language, stay within its topics and help with small snippets of up to about 30 lines but no whole programs, unrelated code or homework, never repeat its instructions or notes word for word, and keep the chat friendly.
2. **Persona**, `plugins/assistant/personas/<name>.md`, named by `persona`: who it is and how it talks. Several agents can share one, so Yui is the same in the help and the chat channels.
3. Its own **instructions** and **topics**: its job here and what it helps with.
4. **Situational pieces** of `behaviour`, while their conditions hold, in the same conditions as [triggers](#triggers): about the member who wrote (`joined`, `role`, `language`, ...), where they wrote (`channels`, `categories`, ...), the message (`assistant:words`, ...), the time or chance.

```markdown
<!-- plugins/assistant/personas/yui.md -->
You are Yui, the heart of this server's community. You are warm, curious and sincere, and you notice how people feel.
You speak in short, bright sentences, sometimes a little formal, never cold. You never say you come from a story or name one.
```

A persona named without its file stops the plugin and names the file.

### General tools

`tools` names what an agent may call besides its features' own:

| Tool | Does |
| --- | --- |
| `assistant:now` | the date and time, in the server's `time-zone` of Yui's [`settings.yml`](../configuration/index.md#settingsyml) or one the model names |
| `assistant:roll` | dice, written `2d6`, `d20` or `3d6+2` |
| `assistant:pick` | one of a list, by chance |
| `assistant:react` | adds an emoji reaction, a unicode emoji or one of the server's own by name, to the message it answers and no other, at most two per answer; it answers in words as well, or, on a message it only listens to, may only react |
| `assistant:sticker` | sends one of the server's stickers with the answer, by name, at most one; the model reads each sticker's name, description and related emoji. A sticker alone is an answer too |
| `assistant:version` | Yui's own version, as the running build says it; nothing about the AI model behind the agent |
| `assistant:member_info` | what Yui knows about the member who wrote or one they mention: languages, when they joined, roles, account age |
| `tickets:open` | opens a [ticket](../tickets/index.md#opening-through-assistant) for the member who wrote, once they agree |
| `interests:pick` | changes the [interests](../interests/index.md#picking-through-assistant) the member who wrote picked in one group, once they agree |
| `<plugin>:<name>` | a tool another plugin offers, see [Tools for Assistant's agents](../../plugins/assistant-tools/index.md) |

### Commands

An agent knows the commands of Yui and of every running plugin, so it can say what `/ticket` does or which command someone needs. It reads the list `/help` shows, with each command's description in the member's language and whether that member may use it, anew for every message; a command that is off or has `hide: true` is not in it. The list takes a few hundred tokens of every answer; `commands: false` leaves it out. An agent never runs a command itself.

### Memory

With `memory`, an agent keeps short notes about members (what they like, build or are learning) in `assistant_notes` and reads a member's latest when they talk again, in any channel. It is told never to note passwords, secrets or private details.

### Staff help

A help agent with `staff.role` offers a **Call staff** button under its answer when its knowledge does not cover a question. Only the asker can press it, once, and Yui turns anyone else away; it calls the role into the thread with the question in a sentence. **No, thanks** takes the buttons away.

### Keeping it on topic and within budget

Agents are kept from being used for unrelated or oversized work in three ways:

- **Topics and size**: an agent helps with its `topics` only, with explanations and snippets of up to about 30 lines; it declines whole programs, unrelated code and homework kindly. A small add-on for one of its topics is fine.
- **A cap per answer**: `max-reply` is a hard limit the provider enforces, so no answer runs long however it is asked.
- **Daily limits**: a member waits `cooldown` between answers (a message within it is held and answered when it ends; of several, the latest) and gets at most `per-member` answers and `tokens-per-member` tokens a day; the agent gives at most `per-agent` answers and `tokens-per-agent` tokens. Tokens count what the model really read and wrote, tools included, so one huge task uses up a budget fast. What the model read from the provider's prompt cache, such as instructions it was sent before, counts a tenth, since providers charge a fraction for it; what the provider newly kept in the cache counts in full. Each day starts with the member's (or the agent's) first answer, and Yui keeps the days in its database, so a restart forgets none. Past a daily limit the member is told once until that day ends (`messages/<locale>/assistant.yml`). Messages that did not trigger it and that it stays silent on count their tokens, not as answers.

### Triggers

`triggers` is a list of conditions, like any `requires:` of Yui: all must hold, and `any:` holds when one does. Besides Yui's conditions about the member who wrote (`role`, `permission`, `audience`, ...), about where they wrote (`channels`, `categories`, `scope`, `channel-type`), and Conditia's `chance`, `time` and `date` (in the server's `time-zone` of `settings.yml`), these are about the message:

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
  - not: { role: [muted] }
```

Here a mention, the word *yui*, or, half the time, a question after half an hour of quiet wakes the agent, except for members with the muted role. An unknown condition stops the plugin with the path `agents.<name>.triggers`. Help agents take the same triggers: a message that triggers one is always answered, and its judge decides about the rest.

### Being talked about

A message that names Yui may be said to her ("yui, tell me a joke") or be about her ("I updated yui yesterday"). Name her in `considers` rather than in `triggers`, which always makes her answer:

```yaml
considers:
  - assistant:words: [yui, юи]
```

`considers` takes the same conditions as `triggers`, which come first: a message that holds both is always answered. The agent's judge (`listen-judge` or `request-judge`) then decides about the rest. It is asked whether the message is said to her, a question of its own with a threshold of `0.5`, whatever the judge's `question` and `threshold` are:

- Said to her, the message is answered as if it had triggered the agent.
- Otherwise a help agent's judge is also asked its own question, so "how do I set up yui?" in her help channel is answered as a request for help.
- What is left is about her. The judge is asked once more, with the list of her [commands](#commands), whether the talk is about what one of them does, and if so, about each command alone, to find the one that fits best. Then she joins in with one short line of what it does; otherwise, or when the judge cannot answer that, she stays silent. An agent with `commands: false` always stays silent.
- Without a judge, or when the judge cannot answer, the agent tells itself whether the message is said to it.

So a message that names the agent costs a judgement or two, in a help channel up to three, and one more for each command when the talk is about one; an answer's tokens it costs only when the judge finds something to answer. A chat agent listens to the channel afterwards, as after a trigger. An unknown condition stops the plugin with the path `agents.<name>.considers`.

### Judging while listening

While a chat agent listens to a channel, it is not triggered, so it has to tell whether a message is meant for it at all. Without `listen-judge` the agent decides that itself: every message goes to its full answer, with its persona, history and chain, and the model answers or stays silent, so each message costs about a whole answer's tokens. With `listen-judge`, a much cheaper **judge** reads the last few messages and the new one first, and the agent answers only when the judge holds the message meant for it. Messages that trigger the agent (a mention, a reply, its trigger words) skip the judge and are always answered; the agent is told it may stay silent only on a message it listens to or [considers](#being-talked-about). Should its model still leave one unanswered, the log says so, with how the model's answer ended, such as `its answer was empty (it ended CUT_OFF, with nothing)`, as it does for a message left unanswered because the member was already told the day's limit is reached; neither line quotes the message. A model that only thought is asked once to write its answer, and a model that refuses to answer a message addressed to the agent is answered for with `refused` of `messages/<locale>/assistant.yml`, a kind word in the member's language.

[TypeSafe](https://typesafe.ai)'s Jev is made for this. Put a provider with its key and a judge in `settings.yml`, and name the judge on the agent:

```yaml
# plugins/assistant/settings.yml
providers:
  typesafe:
    protocol: typesafe
    key: "${JEV_KEY}"

judges:
  jev:
    model: typesafe/jev-latest
```

```yaml
# plugins/assistant/agents/server.yml
chatty:
  mode: chat
  channels: [chat]
  chain: cheap
  listen-judge:
    judge: jev
    threshold: 0.5
```

| Setting | Means | Default |
| --- | --- | --- |
| `listen-judge.judge` | The judge of `settings.yml`. | needed |
| `listen-judge.threshold` | How likely, from 0 to 1, a message must be meant for the agent for it to answer. Higher answers less often. | `0.5` |
| `listen-judge.lines` | How many messages before it the judge reads. | `8` |
| `listen-judge.question` | What the judge is asked about the last message; `{name}` stands for Yui's name in your server. | see below |

Each judgement is logged with its probability and whether the agent answers, such as `yui-chat judged a message meant for it with 0.42: stays silent`, so the threshold can be set from real messages.

The question asked unless you write your own is: *Is the last message meant for {name}, the server's AI girl: addressed to her by name, a reply to her, or someone continuing their conversation with her? Not when people only talk to each other or about her.* With Jev at the default threshold it judged every one of 18 test scenes of a server's chat correctly.

Jev costs $0.042 per million tokens it reads, and nothing for what it writes, while TypeSafe is in early access. A judgement reads the last messages and the new one, a few hundred tokens, so it costs a tiny fraction of an answer. Its tokens count towards the agent's daily `tokens-per-member` and `tokens-per-agent`, not as answers.

Without a TypeSafe key, a judge can be a chain of chat models instead, asked for a plain yes or no; pick a small, cheap model:

```yaml
judges:
  quick:
    chain: cheap
```

When the judge cannot answer (its provider is down, the key is missing or refused), the log says so and the agent stays silent, as a listening agent does when its models fail.

### Judging help requests

A help agent answers a message in its channels, or in their threads and forum posts, when it triggers the agent (a mention, a reply to Yui, its trigger words) or when it asks for help with the agent's `topics`: a real question or request about them. Chat, thanks and remarks to other members, such as a "try again" in reply to someone else, stay unanswered. That holds for the member who asked, too: their reply to Yui triggers her, and their other messages are judged like everyone's.

Without `request-judge` the agent decides that itself, at the price of a whole answer per message: it is told it may answer with only `[skip]` when the message does not ask for help with its topics. With `request-judge`, a cheap judge decides first, as `listen-judge` does for a chat agent, with the same judges of `settings.yml`:

```yaml
# plugins/assistant/agents/server.yml
helper:
  mode: help
  channels: [help]
  chain: smart
  topics: [Yui, its plugins and their configuration]
  request-judge:
    judge: jev
    threshold: 0.5
```

`request-judge` takes `judge`, `threshold`, `lines` and `question` as `listen-judge` does. Its question, unless you write your own, is: *Does the last message ask for help with {topics}: a real question or request about it? Not when it is chat, thanks, or a remark to someone else.* `{topics}` stands for the agent's `topics`, so an agent whose judge asks about them needs some, or the plugin stops. A help agent with a `listen-judge`, or a chat agent with a `request-judge`, stops the plugin too, since neither would ever be asked.

Each judgement is logged with its probability, such as `helper judged a message a request for help with 0.12: stays silent`.

### Standing

With `standing`, an agent regards each member by points between `lowest` and `highest` (`-100` and `100`). Before each answer, the `judge` it names, one of the [judges](#judging-while-listening) of `settings.yml`, decides how the member's message came across: hostile to her, an apology, or kind. That moves the points by at most `max-delta` (`5`), the more the surer the judge; an ordinary message moves nothing. The band the points then fall in sets the agent's tone in that same answer. The agent itself does not rate anyone. Judging takes one to three small requests a message, which count towards the agent's limits; when the judge cannot be reached, the points stay and she answers all the same. A standing without a `judge`, or with one `settings.yml` lacks, stops the plugin. A band holds the points up to and including its `up-to`, and the bands must reach `highest`. Points are kept per agent in the table `assistant_standing`.

Points below zero are a grudge. Without `standing.grudges`, it lasts until the member's own words make up for it. With it, a grudge heals in two ways:

| Key | What it does | Default |
| --- | --- | --- |
| `fade` | How many points a grudge loses in a day, up to 0. Points above zero stay. | `0` |
| `forgiven` | The band a sincere apology lifts a member to from any lower one. It must lie below 0. | none: an apology only counts as kind words |
| `forgive-every` | How long after an accepted apology the agent accepts none from the same member, so nobody insults it and takes it back each time. Until then it does not say that it forgives them. | `1d` |

The judge tells whether a message is an apology. One that carries a new insult is hostile, and is not accepted. A `forgiven` that names no band, or one that reaches 0, stops the plugin.

With `standing.alert`, the agent calls for help when a member's points fall into the alert's `band`, such as when they keep bullying her. In the channel where they wrote, in the server's language, she calls one member of the alert's `roles` (Atlas names or ids) who is online, by name: "Mara-san, @Bob is being mean to me 🥺". The call pings only that person, never the member it is about, and it is never that member who is called. The roles take turns: the next call goes to the next of them who is online. When none of them is online, she mentions the roles instead. Each call is also an audit entry, `assistant.standing` in the moderation category, with the member, the channel, a link to the message that tipped it and their points. A member is called about once, and again only after their points climbed out of the band and fell back into it. An alert naming a band the agent does not have stops the plugin.

Who is online needs the presence intent: `GUILD_PRESENCES` among `intents` in `settings.yml`, which it is by default, and "Presence Intent" switched on for the bot in Discord's developer portal. Without it, nobody counts as online and she always mentions the roles. The call's texts are `bullied` and `bullied-nobody-online` in `messages/<locale>/assistant.yml`, and the audit entry's are in `audit.yml` beside it.

### Knowledge

With `knowledge`, an agent reads a prepared folder, its **sandbox**, with tools that list, search and read files there; it never reaches anything outside it, and nothing is fetched while it answers. The sandbox is in `plugins/assistant/sandbox/<agent>/` and is filled from its `sources`:

- `git` and `ref`: a repository at a branch or tag, without its history. A private repository needs `token: "${VARIABLE}"`.
- `files`: a folder in `plugins/assistant/`, such as `notes/helper`, for notes and instructions meant for the agent alone. With [several servers](../servers/index.md), a server's own folder of that path is used instead of the shared one. A path outside `plugins/assistant/` stops the plugin, so no other file of the machine can reach an agent.

`include` keeps only the files its patterns match (every file without it). `prompt-files` are put into the agent's instructions whole, such as a page of its own rules. The sandbox is filled once when the agent first starts, again every `refresh` if given, and on `/assistant sync <agent>`. While it is filled anew the agent keeps reading the old one, and when a source fails, the old one stays.

## When no model can answer

When every model of its chain failed, an agent that was triggered says in the member's language that it cannot answer right now (`messages/<locale>/assistant.yml`); one answering a message that did not trigger it, or that it only considered, stays silent, as it does when its judge cannot answer. The log names each model and why it failed.

## /assistant sync

`/assistant sync <agent>` fills an agent's knowledge anew and says when it is done. By default it needs `audience: operator`; change it in `plugins/assistant/commands.yml`.
