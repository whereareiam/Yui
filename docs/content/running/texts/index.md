---
title: Texts
description: Translate Yui and change what it says, in a file or a folder per language in messages/.
---

Everything Yui says is a text with a key. Yui brings its texts in English, Russian and German; you change them, or add another language, in `messages/<locale>/`, a folder per Discord locale, with one file per subject. A text you write there replaces the one Yui brings, and only that text:

```text
messages/
  de/
    commands.yml      descriptions, arguments and replies of commands
    conversations.yml the close warning and the transcript
    audit.yml         the audit trail's entries
    embeds.yml        the author and footer of Yui's own kinds of embed
    interactions.yml  what a member reads on a button meant for someone else
    languages.yml     the names of languages
    words.yml         buttons and small words: Cancel, Confirm, Back
    embed.yml         the dialog of /embed
    panels/           the texts of the panels of panels/, see Panels
plugins/onboarding/messages/de/
    journey.yml       a plugin's texts, in its own folder
```

A file needs only the texts you change; everything else keeps its default. Yui speaks a member's primary language when it has texts in it, and falls back to `en-US` for any text a locale does not have.

```yaml
# messages/de/commands.yml
clear:
  description: "Löscht das Profil eines Mitglieds"
  success: "Das Profil von {user} wurde gelöscht."
update-check:
  description: "Sucht nach Updates von Yui und seinen Plugins"
```

Keys are written in kebab case. A command's texts are under its id in `commands.yml`, such as `update-check`, with its `description`, its `example` for `/help` and a description of each argument under `variables`. A language's name is under its locale:

```yaml
# messages/de/languages.yml
de:
  name: "Deutsch"
en-US:
  name: "Englisch"
```

A plugin's texts work the same way in `plugins/<id>/messages/`, with its own file names.

## One file per language

A language with few texts of yours may be one file, named by its locale, instead of a folder or beside it. The names of the folder's files are then the first level inside it:

```yaml
# messages/de.yml
commands:
  clear:
    success: "Das Profil von {user} wurde gelöscht."
languages:
  de:
    name: "Deutsch"
```

This is the same as `clear.success` in `messages/de/commands.yml` and `de.name` in `messages/de/languages.yml`. In `plugins/<id>/messages/de.yml` the first level is the plugin's own subjects. Write a text in one place only: when the file and the folder both have it, Yui says so in the log and uses one of them.

## How a text is written

Texts are ICU messages: values go in braces, and plurals and choices are written in the text itself:

```yaml
done: "{count, plural, one {# Nachricht gelöscht} other {# Nachrichten gelöscht}}."
```

A value Yui inserts, such as a member's name, is shown as written, never read as Discord markdown. A text a file lists as several lines is one text with line breaks.
