---
title: Texts
description: Declare a plugin's texts with their English defaults in code, and resolve them in a member's language.
---

Everything a member reads is a text, declared in code with its English default and translated by the server owner in `plugins/<id>/messages/`, in a folder or a file per language. A plugin declares its texts as methods of an interface annotated with Semantica's `@Messages`; Yui's Gradle plugin runs Semantica's processor, which checks every default when the plugin compiles and packs the defaults into its jar. Yui finds them through the plugin's main class when the plugin starts, and drops them when it stops.

## Declare them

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

| Declaration | Key |
| --- | --- |
| `@Messages("greeting.commands")` | the prefix of every key below it; it starts with the plugin's id |
| `Hello hello()` | a group: its methods are `greeting.commands.hello.*` |
| `Message reply(String mention, String emoji)` | `greeting.commands.hello.reply`, with the arguments `{mention}` and `{emoji}` |

Method names become keys in kebab case: `Message userInfo()` is `user-info`. The first segment after the plugin's id is the file a server owner writes, so `greeting.commands.hello.reply` is `hello.reply` in `plugins/greeting/messages/<locale>/commands.yml`. In a language's one file, `plugins/greeting/messages/<locale>.yml`, it is `commands.hello.reply`; choose the segment as the subject the texts are about, so that file reads well too.

`@Default` holds the English text as an ICU message; several strings are the lines of one message. The text's arguments are the method's parameters by name: text, numbers, dates, booleans, enum constants, or another `Message`, which is resolved in the same language and keeps its markdown. A `{count, plural, one {# member} other {# members}}` needs a number parameter. The build fails on a default that is no valid message, an argument that is no parameter, or a message without a default.

## Use them

The processor writes `Generated<Interface>` beside each interface, a class with a constructor without parameters. Resolve its messages with Yui's `TextService`, which a plugin's beans get injected like any other of Yui's:

```java
@Component
@RequiredArgsConstructor
public class HelloCommand {
	private static final CommandMessages MESSAGES = new GeneratedCommandMessages();

	private final TextService texts;

	@Definition("hello")
	@Command("hello")
	public void onCommand(Interaction interaction) {
		Fluctlight member = interaction.getFluctlight();
		String reply = texts.resolve(MESSAGES.hello().reply(member.getAsMention(), "👋"), member);

		interaction.getReplyCallback().reply(reply).setEphemeral(true).queue();
	}
}
```

| `TextService` | Language |
| --- | --- |
| `resolve(message, member)` | the member's primary language |
| `resolve(message, userId)` | the language of the user with that id, Yui's default locale when Yui does not know them |
| `resolve(message, locale)` | that Discord locale, such as each locale of an audit entry |
| `resolve(message)` | Yui's default locale, as the audit trail is written |

A language without the text falls back along the member's languages to English. The result is ready for Discord: what the text writes keeps its markdown, and the values inserted are shown as written, never read as markdown.

## A command's texts

Discord shows a command's description, an example in `/help`, and a description of each argument. Yui finds them by the command's id in `commands.yml` and the argument names of its usage: `<id>.commands.<command>.description`, `.example` and `.variables.<argument>`. Declare them as a group per command whose method names are the command's id and arguments in kebab case:

```java
@Messages("onboarding.commands")
public interface CommandMessages {
	Verify verify();                         // onboarding.commands.verify.*

	interface Verify {
		@Default("Starts onboarding for a member by hand")
		Message description();

		@Default("/yui verify @Asuna")
		Message example();

		Variables variables();

		interface Variables {
			@Default("The member to verify")
			Message user();                  // the <user> of "{command} {alias} <user>"
		}
	}
}
```

The command `update-check` is the group of `UpdateCheck updateCheck()`. A key Yui does not find is shown as written.

## Texts of an open set

When each member of a set nobody lists in code has texts, such as badges a server owner defines, a `@Segment` parameter opens a group under its value:

```java
@Messages("badges.badges")
public interface BadgeMessages {
	Badge badge(@Segment String id);         // badges.badges.<id>

	interface Badge {
		Message name();                      // badges.badges.<id>.name
		Message description();
	}
}
```

A group below a segment opens no segment of its own. Where the set is nested, as Interests' items inside its groups, name the keys with `Message.of("interests.groups." + group + ".items." + item + ".name")`, which the file `messages/<locale>/groups/<group>.yml` holds as `items: { <item>: { name: ... } }`.

Their texts have no default; the server owner writes them, `<id>: { name: ..., description: ... }`. Ask `texts.has(message)` before showing one that may be missing, and show something else without it, as the badge's id:

```java
Message name = BADGES.badge(id).name();
String shown = texts.has(name) ? texts.resolve(name, member) : id;
```

## Other languages

The processor writes the defaults of `@Default` in English. A plugin ships its texts in other languages in its jar, as files beside them: `src/main/resources/META-INF/semantica/<locale>/` with the path of the interface's prefix, `ru/greeting/commands.yml` for `@Messages("greeting.commands")`, holding the same keys:

```yaml
hello:
  reply: "Привет, {mention}"
```

A language may also be one file, `src/main/resources/META-INF/semantica/ru.yml`, which holds whole keys, the plugin's id first:

```yaml
greeting:
  commands:
    hello:
      reply: "Привет, {mention}"
```

A server's `plugins/<id>/messages/` replaces any of them, text by text. `me.whereareiam.yui.plugin` checks them on `check` with `verifyTexts`: every language holds every declared text and no other, and each text is a valid message, inserts no value its default does not have, leaves out none its default always shows, and has every plural form its language needs. Russian needs `one`, `few`, `many` and `other`, as in `{count, plural, one {# участник} few {# участника} many {# участников} other {# участника}}`; a plural of exact values alone, such as `{count, plural, =1 {Member} other {Members}}`, needs no more as long as it does not show the number. `build/verify-texts/report.txt` names each mismatch.

## Yui's own texts

Yui's API declares texts plugins share: `Words` (`Cancel`, `Continue`, `Back`, ... and the command categories), `LanguageMessages` (the names of the languages `languages.yml` offers) and `CommandErrorMessages` (what a member reads when a command cannot run). Use them through `new GeneratedWords()` and the others, like a plugin's own. To show a language, inject `LanguageNames` rather than reading `LanguageMessages`: it falls back to Discord's name for a language without a text, and gives the emoji of `languages.yml` only when Discord takes it.

For a short answer to a command or a click, inject `Replies` (see [Buttons, menus and replies](../components/index.md#replies)).

## Embeds and the audit trail

Inject `Embeds` (`me.whereareiam.yui.api.message.embed`) for an embed in the server's style: each kind (`primary`, `secondary`, `success`, `warning`, `error`, `info`) starts with the colour, author and footer `style/embeds.yml` gives it, as the style stands after the last `/reload`.

A plugin whose embeds the server should shape ships them as an `EmbedDefaults` bean, under bare names that Yui gives the plugin's id (`feeds:star`), and fills them with `embeds.of(name, values)`. The server changes them in `style/embeds.yml`, slot by slot, and may write its own that extend them; a plugin that lets its settings name an embed checks it with `embeds.faults(embed, known)`, which also tells when the embed inserts a value the plugin never gives:

```java
@Component
public class StarEmbeds implements EmbedDefaults {
	public Map<String, Embed> embeds() {
		Embed star = new Embed();
		star.setTitle("[{project}] New star added");
		star.setLink("{project.url}");

		return Map.of("star", star);
	}
}

channel.sendMessageEmbeds(embeds.of("stars:star", Map.of(
		"project", Value.text("whereareiam/Yui"),
		"project.url", Value.text("https://github.com/whereareiam/Yui")
)).build()).queue();
```

To let the server choose how one of your messages looks, hold an `Embed` in your settings, `Embed.of("success")` by default; its file then takes the name of an embed or one written in place. Fill it with `embeds.of(ChosenEmbed)`, which shows what your code brings where the chosen embed sets nothing, and list it in an `EmbedChoices` bean, so Yui checks it as the plugin starts and on every reload:

```java
@Component
@RequiredArgsConstructor
public class GreetingEmbeds implements EmbedChoices {
	private final ObjectProvider<GreetingSettings> settings;
	private final TextService texts;
	private final Embeds embeds;

	public List<EmbedChoice> choices() {
		return List.of(new EmbedChoice("settings.yml: embeds.hello", settings.getObject().getEmbeds().getHello(), Set.of("member")));
	}

	public MessageEmbed hello(Fluctlight member) {
		return embeds.of(ChosenEmbed.builder()
				.embed(settings.getObject().getEmbeds().getHello())
				.value("member", Value.text(member.getAsMention()))
				.own(new EmbedBuilder().setTitle(texts.resolve(MESSAGES.title(), member)).build())
				.language(member.getPrimaryLanguage())
				.build()).build();
	}
}
```

Replies, errors, dialogs and the audit trail keep to Yui's own kinds.

Text written in a config, such as an embed's, is resolved with `texts.resolve(Content, values)`, or `texts.plain(...)` for an address or a line Discord shows without markdown.

Inject `AuditService` to post an entry of the audit trail. `embed` and `text` build the entry in Yui's default locale, and only when `audit.yml` posts or keeps it:

```java
audit.embed(AuditCategory.MEMBERS, "interests.picked", locale -> embeds.info()
		.setTitle(texts.resolve(MESSAGES.picked().title(), locale))
		.setDescription(texts.resolve(MESSAGES.picked().description(member.getAsMention()), locale))
		.build());
```

In a plugin's tests, `KeyTextService` gives every text as its key and values, `PlainEmbeds` starts every embed empty and `RecordingAuditService` records each entry; see [Testing](../testing/index.md).
