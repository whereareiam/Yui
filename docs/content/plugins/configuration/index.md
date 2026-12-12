---
title: Configuration
description: Read a plugin's own files and folders from plugins/<id>/, with Yui's value types, checked ids and reloads.
---

A plugin's files are in `plugins/<id>/`. Extend `PluginConfigProvider` for each: it reads the file the way Yui reads its own, durations, colours, locales, environment variables, enums in camel case, and reads it again on `/yui reload` (see [Reloading](#reloading)). The file is never written; what it leaves out takes the defaults.

`commands.yml` is the exception: Yui reads it by itself over the defaults the plugin declares, see [Commands](../commands/index.md).

```java
@Getter
public class GreetingSettings {
	private final String emoji;

	public GreetingSettings() {
		this("👋");
	}

	@JsonCreator
	public GreetingSettings(@JsonProperty("emoji") String emoji) {
		this.emoji = emoji;
	}
}
```

A model's fields are final: the file is read through the constructor marked `@JsonCreator`, each parameter named by `@JsonProperty` as the key it takes, and the constructor without parameters holds the defaults.

```java
@Component
public class SettingsProvider extends PluginConfigProvider<GreetingSettings> {
	@Override
	protected GreetingSettings load() {
		return read("settings", new GreetingSettings());
	}

	@Override
	public Class<GreetingSettings> getObjectType() {
		return GreetingSettings.class;
	}
}
```

The provider is a Spring factory: inject `ObjectProvider<GreetingSettings>` and call `getObject()` where the value is used, so a reload takes effect.

A model with many settings may be read through its builder instead, as Yui's own are: Lombok's `@Builder` with `@Jacksonized`, and `@Builder.Default` on a field that has a default.

```java
@Getter
@Builder
@Jacksonized
@AllArgsConstructor
public class GreetingSettings {
	@Builder.Default
	private final String emoji = "👋";
}
```

A key of two words is written in kebab case in the file and named with Jackson's `@JsonProperty("verified-role")` on the field and on its parameter.

## A file of named entries

For a file whose top level is a map of names the server owner chooses, such as Interests' `topics.yml`, read each entry with `readMap`:

```java
@Override
protected Topics load() {
	return new Topics(readMap("topics", Topic.class));
}
```

The entries keep the file's order. A value written in code, such as a default list of requirements, is read with `getReader().parse("- audience: moderator", Requirements.class)`.

## A folder of files

For a folder the server owner fills with files of named entries, such as one file per event, read them all with `readFolder`. Each file's entries come by the file's path inside the folder, without extension; subfolders count:

```java
@Override
protected Lobbies load() {
	// lobbies/server.yml and lobbies/events/winter.yml
	return new Lobbies(readFolder("lobbies", LobbySettings.class, Uniqueness.ACROSS_FILES));
}
```

Paths and entry names name texts, so each is an id (see below); one that is not, or an entry that does not fit, stops the read with the file. `Uniqueness.ACROSS_FILES` also refuses a name taken in two files, for entries known by their name alone; `Uniqueness.PER_FILE`, and `readFolder` without it, lets two files name the same entry.

For a folder whose every file is one whole model, as Interests' `groups/`, `readFiles` reads each file like `read`, completed by the defaults it makes once for each file; its paths are ids too:

```java
@Override
protected Groups load() {
	return new Groups(readFiles("groups", Group::new));
}
```

## Ids

An id the server owner writes, which names texts, buttons or other entries, is a `ConfigId`: lower-case letters, digits and `-`, starting with a letter or digit. A model that holds one, as a field or as a map's key, is checked as the file is read, and a wrong id stops the read with the id and its file:

```java
@Getter
public class Topic {
	private final ConfigId group;

	@JsonCreator
	public Topic(@JsonProperty("group") ConfigId group) {
		this.group = group;
	}
}
```

`ConfigId.isValid` checks a value written in code the same way.

## Reloading

`/yui reload` reloads every `Reloadable` bean of the plugin while it runs, its providers among them; nothing registers itself. It goes stage by stage, each `Reloadable` naming its own with `stage()`: first every file (`FILE`, which every provider is), then the names others refer to (`NAME`, such as audiences), then whatever uses them (`USE`, the default). A bean that builds something from a file implements `Reloadable` and is reloaded after the file:

```java
@Component
@RequiredArgsConstructor
public class Greetings implements Reloadable {
	private final ObjectProvider<GreetingSettings> settings;

	@Override
	public void reload() {
		// build again from settings.getObject()
	}
}
```
