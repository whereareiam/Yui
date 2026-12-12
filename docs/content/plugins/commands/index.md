---
title: Commands and buttons
description: Define commands the server owner can configure, and handle buttons and menus under the plugin's id.
---

A command is a `CommandDefinition` from the plugin's `DefinitionProvider` (see [Your first plugin](../index.md#a-command)) and a method with `@Definition` and `@Command`:

```java
@Definition("verify")
@Command("verify <user>")
public void onCommand(Interaction interaction, @Argument("user") Fluctlight target) {
	interaction.deferReply(true).queue();
	// ...
}
```

The definition's `requires` is the default the server owner may change in the plugin's `commands.yml`, read with `getReader().parse(...)`. Yui checks it before the method runs and answers with the command's `denied` text when it fails; a command whose requirements come down to Discord permissions is also hidden from members without them.

## Buttons and menus

A command that shows buttons or menus handles them with `@ComponentListener`, under the plugin's id; see [Buttons, menus and replies](../components/index.md). Its short answers, such as that something worked or why it cannot, go through `Replies`, and a question before something that cannot be taken back is a [confirmation](../dialogs/index.md#confirmations).
