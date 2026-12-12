---
title: Commands and buttons
description: Define commands the server owner can configure, and handle buttons and menus under the plugin's id.
---

A command is a `CommandDefinition`, whose defaults a `CommandDefaults` bean of the plugin declares (see [Your first plugin](../index.md#a-command)), and a method with `@Definition` and `@Command`:

```java
@Definition("verify")
@Command("verify <user>")
public void onCommand(Interaction interaction, @Argument("user") Fluctlight target) {
	interaction.deferReply(true).queue();
	// ...
}
```

Yui reads the plugin's `commands.yml` over the defaults of all its `CommandDefaults` beans, so the server owner may change any part of a definition; two beans that define the same command stop the plugin. The definition's `requires` is a value written in code, read with an injected `ConfigReader`:

```java
@Component
@RequiredArgsConstructor
public class CommandsTemplate implements CommandDefaults {
	private final ConfigReader reader;

	@Override
	public @NotNull Map<String, CommandDefinition> commands() {
		return Map.of("verify", CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("verify"))
				.usage("{command} {alias} <user>")
				.category(CommandCategory.ADMINISTRATION)
				.requires(reader.parse("- audience: moderator", Requirements.class))
				.build());
	}
}
```

Yui checks the requirements before the method runs and answers with the command's `denied` text when it fails; a command whose requirements come down to Discord permissions is also hidden from members without them.

## Buttons and menus

A command that shows buttons or menus handles them with `@ComponentListener`, under the plugin's id; see [Buttons, menus and replies](../components/index.md). Its short answers, such as that something worked or why it cannot, go through `Replies`, and a question before something that cannot be taken back is a [confirmation](../dialogs/index.md#confirmations).
