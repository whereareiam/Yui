---
title: Atlas names
description: Let your plugin's settings name roles and channels through Atlas, and add kinds of your own.
---

A setting that means a role, a channel, a category, a user or an emoji is declared with its reference type, so the server owner can write an [Atlas](../../running/atlas/index.md) name or the id:

```java
@Getter
public class GreetingSettings {
	private final @Nullable RoleRef greeterRole;
	private final @NotNull List<ChannelRef> channels;

	@JsonCreator
	public GreetingSettings(@JsonProperty("greeter-role") @Nullable RoleRef greeterRole,
							@JsonProperty("channels") @NotNull List<ChannelRef> channels) {
		this.greeterRole = greeterRole;
		this.channels = channels;
	}
}
```

Yui checks each name when it reads the file: one Atlas does not know, one without the kind, or one that stands for several in a field of one thing stops the plugin with the path. Ask `Atlas` for the ids where they are used, so they follow `/yui reload`:

```java
long role = atlas.id(settings.getGreeterRole());
Set<Long> channels = settings.getChannels().stream().flatMap(channel -> atlas.ids(channel).stream()).collect(toSet());
```

The types are `RoleRef`, `ChannelRef`, `CategoryRef`, `UserRef` and `EmojiRef` in `me.whereareiam.yui.api.atlas.ref`. Tests use `MappedAtlas` from Yui's test fixtures: `MappedAtlas.empty().with("staff", DiscordKind.ROLE, 1L, 2L)`.

## Kinds of your own

A plugin that names something Discord has beyond those, such as forum tags, registers a kind as a bean. Server owners then write it in `atlas/` under its names, `/yui atlas` lists it and the check at startup asks it about each id:

```java
@Component
public class ForumTagKind implements AtlasKind {
	public @NotNull String singular() { return "forum-tag"; }

	public @NotNull String plural() { return "forum-tags"; }

	public @NotNull Optional<String> describe(@NotNull Guild guild, long id) {
		return tags.find(guild, id).map(ForumTag::getName);
	}
}
```

A setting of such a kind holds the text and asks `atlas.ids(kind, text)`. The kind goes when the plugin stops.
