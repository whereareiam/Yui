---
title: Your first plugin
description: Build a plugin with a command and its texts, and load it into Yui.
---

A plugin is a jar that Yui loads from its `plugins/` folder into a Spring context of its own, beneath Yui's. Yui registers what the context holds by itself, its commands, actions, texts, listeners, conditions, journey steps and tables, and removes all of it when the plugin stops. The example below is `examples/plugin` in Yui's repository: `/hello` greets whoever runs it.

## The build

Yui's Gradle plugin writes the plugin's descriptor, `yui-plugin.yml`, from the build and packs the jar:

```kotlin
plugins {
    id("me.whereareiam.yui.plugin") version "<yui version>"
    id("io.freefair.lombok") version "9.8.3"
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

yuiPlugin {
    id.set("greeting")
    main.set("com.example.greeting.Greeting")
}

dependencies {
    compileOnly("me.whereareiam.yui:api:<yui version>")
}
```

The Gradle plugin, Yui's API and what other plugins use of Yui's own, such as `me.whereareiam.yui:onboarding-api` and `links-api`, come from Yui's repository, which `settings.gradle.kts` names for plugins and for dependencies:

```kotlin
pluginManagement {
    repositories {
        gradlePluginPortal()
        maven("https://registry.whereareiam.me/maven/packages")
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven("https://registry.whereareiam.me/maven/packages")
    }
}
```

A plugin never compiles against `me.whereareiam.yui:common`, Yui's implementation; a test that reads a plugin's files the way Yui does may take it as `testImplementation`.

| `yuiPlugin` | Meaning |
| --- | --- |
| `id` | the plugin's id; its folder is `plugins/<id>/` and its texts' keys start with it |
| `main` | the main class |
| `dependencies` | ids of plugins it needs; they start first |
| `exports` | packages plugins that depend on it may use, such as its own `-api`; see [Extension points](./extension-points/index.md) |
| `updates` | where its releases are, `GITHUB:owner/repository`, for Yui's updater |

Modules listed under `bundled` in `dependencies { }` are packed into the jar; a plugin's own `-api` goes there. Yui's API, JDA, Spring, Jackson, Hibernate, Conditia, Semantica, Jakarta Persistence and SLF4J are provided by Yui: take them `compileOnly`, and never pack them or load them through Attache, since a plugin always gets Yui's copy of them. Another part of Spring, such as `spring-web`, a plugin loads through Attache in the version of Yui's Spring; the libraries Spring logs and measures with, Commons Logging and Micrometer, are Yui's too. A plugin that reads JSON itself does it with Yui's Jackson, the same that reads its configuration. The Gradle plugin also runs Semantica's processor, of the Semantica the Yui it was released with uses, which checks the plugin's [texts](./texts/index.md) and packs their defaults.

## The main class

```java
@Plugin
public class Greeting implements YuiPlugin {
	public static final String ID = "greeting";
}
```

`@Plugin` makes the class the configuration of the plugin's context and scans its package. `YuiPlugin` has `enable` and `disable` for what the plugin does beyond what Yui registers.

## A command

A command has a definition, which the server owner may change in `plugins/greeting/commands.yml`, and a method. The plugin declares the definition's defaults in a `CommandDefaults` bean; Yui reads `commands.yml` over them, and again on `/yui reload`:

```java
@Component
public class CommandsTemplate implements CommandDefaults {
	@Override
	public @NotNull Map<String, CommandDefinition> commands() {
		return Map.of("hello", CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("hello"))
				.usage("{alias}")
				.category(CommandCategory.FUN)
				.cooldown(new CommandCooldown(true, Duration.ofSeconds(5), null))
				.build());
	}
}
```

Its texts, the description and example Discord shows and the reply, are declared with their English defaults:

```java
@Messages("greeting.commands")
public interface CommandMessages {
	Hello hello();

	interface Hello {
		@Default("Says hello")
		Message description();

		@Default("/hello")
		Message example();

		@Default("Hello {mention} {emoji}")
		Message reply(String mention, String emoji);
	}
}
```

```java
@Component
@RequiredArgsConstructor
public class HelloCommand {
	private static final CommandMessages MESSAGES = new GeneratedCommandMessages();

	private final ObjectProvider<GreetingSettings> settings;
	private final TextService texts;

	@Definition("hello")
	@Command("hello")
	public void onCommand(Interaction interaction) {
		Fluctlight member = interaction.getFluctlight();
		String reply = texts.resolve(MESSAGES.hello().reply(member.getAsMention(), settings.getObject().getEmoji()), member);

		interaction.getReplyCallback().reply(reply).setEphemeral(true).queue();
	}
}
```

The usage `{alias}` makes `/hello` a command of its own; `{command} {alias}` makes it `/yui hello`. `GeneratedCommandMessages` is written by Semantica's processor, which Yui's Gradle plugin runs; see [Texts](./texts/index.md).

## Loading it

```bash
./gradlew build
cp build/libs/greeting-1.0.0.jar /path/to/yui/plugins/
```

Then `/yui plugin` lists `greeting` as enabled, and `/hello` answers. A plugin that fails to start is listed as failed, with the reason in Yui's log.

Next: [Configuration](./configuration/index.md) and [Texts](./texts/index.md).
