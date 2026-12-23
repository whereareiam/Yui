---
title: Trying conversations
description: Play written conversations with a server's agents and real models, and check how they answer.
---

Tests with a scripted model check Assistant's code, not how an agent talks: a changed persona, instruction or model shows only in what a real model answers. For that, write conversations down and have them played. A conversation goes through the same code as a message in Discord: who is addressed, the judge, the agent with its features, and what is posted.

Playing costs tokens at the providers of your `settings.yml`. Only you start it; no build, test or workflow does.

## Write conversations

Keep them in a folder beside your server's configuration, `rules.yml` with what counts for all of them and the conversations by name in any number of files in `conversations/`:

```yaml
# rules.yml
at: "2026-11-18T15:00:00Z"
commands:
  ticket: Open a private ticket with the team of a topic
never:
  - '@\W?(everyone|here)\b'
rarely:
  '(?<!\*)\*[^*\n]+\*(?!\*)': 0.15
```

```yaml
# conversations/forgiveness.yml
plain-sorry:
  channel: general
  points: { Kai: -60 }
  before:
    - "Kai: you are useless"
    - "Yui: That is not okay."
  chat:
    - { by: Kai, says: "@Yui sorry", answers: true, band: hurt }
```

| In `rules.yml` | What it sets |
| --- | --- |
| `at` | When the conversations take place, so what an agent says by the hour or date is the same in every run. Now, when left out. |
| `commands` | Yui's commands by what members type, with their descriptions. |
| `closed` | Those of the commands the people in the conversations may not use. |
| `never` | Patterns no answer may hold. |
| `rarely` | Patterns only some answers may hold, each with the largest share of a run's answers. |

| In a conversation | What it sets |
| --- | --- |
| `channel` | The channel, as your agents' `channels` name it. |
| `points` | People's points with the agent at the start; 0 for whoever is not named. |
| `forgiven` | How long ago the agent accepted someone's apology, such as `{ Kai: 2h }`. |
| `before` | What was said before, as `Name: text`. The agent reads it and does not answer it. |
| `chat` | The messages that are played, 20 seconds apart. |

A message has `by` and `says` (`@Yui` mentions her), and `reply: true` when it replies to her last message. What it expects is optional: `answers` (`false` when she has to stay silent), `band` (the writer's band afterwards), and the patterns the answer `has` and `lacks`. Patterns are regular expressions; upper and lower case are alike. They catch coarse mistakes only, so read the answers yourself, above all in sensitive conversations.

## Play them

```bash
./gradlew :plugins:plugin-assistant:assistant-conversations:conversations --args="config=/srv/yui/plugins/assistant conversations=/srv/yui-conversations tokens=100000 only=forgiveness/"
```

| Argument | What it sets |
| --- | --- |
| `config` | The folder `plugins/assistant` of your configuration; a server's own folder over the shared one follows after a comma. |
| `conversations` | The folder with `rules.yml` and `conversations/`. |
| `tokens` | The most tokens the run may spend, cached ones included. A request is sent only when one as large as the largest so far still fits beside those running; the first one without room ends the run, which says what it did not finish. |
| `only` | Starts of the conversations' names, separated by commas: `forgiveness/` for a file, `forgiveness/plain-sorry` for one. All, when left out. |
| `times` | How often each is played, `1` when left out. Repeat one whose result you doubt, since a model answers differently each time. |
| `knowledge` | Where the agents' knowledge is kept between runs. |

The keys your `settings.yml` names as `${NAME}` are read from standard input, one `NAME=value` a line, and stand in no file, argument or environment. End the input with Ctrl-D. With `tokens=0` nothing is asked, which checks that the files can be read.

The run prints every conversation with what is not as expected, and at the end the tokens it spent by model and kind. It fails when something is not as expected, was not finished, or a request failed.
