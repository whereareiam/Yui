---
title: Buttons, menus and replies
description: Make buttons and menus under the plugin's id, let only one member use them, answer in a reply only they see, and let members pick a language.
---

## Buttons and menus

Inject `InteractionService`: the plugin's own one qualifies every path with the plugin's id, so two plugins never handle each other's clicks.

```java
Button done = interactions.createButton(ButtonStyle.SUCCESS, "done", label, attributes);
```

```java
@ComponentListener("done")
public void onDone(@NotNull ButtonInteractionEvent event) {
	event.deferEdit().queue();
	String session = interactions.getAttributes(event).get(JourneyKeys.SESSION_ID).orElse(null);
	// ...
}
```

A listener method is public and takes the event, or the member's `Fluctlight` and then the event; Yui refuses to start a plugin with a listener that is not public. A listener that throws is logged.

`ComponentAttributes` carry values with a button or menu to its handler; a payload carries one string. Both stay in memory: after a restart the button still reaches its listener, but carries nothing.

`ButtonGrid.rows` lays buttons out in rows of five, the most Discord shows in one. Put Continue or Cancel last: they fill what the last row leaves free.

```java
List<Button> buttons = new ArrayList<>(choices);
buttons.add(proceed);
message.setComponents(ButtonGrid.rows(buttons));
```

## Who may use a component

A button or menu in a channel others see, such as a step on the onboarding message, is usually meant for one member. Say so in its attributes, and Yui checks it before the listener runs:

```java
ComponentAttributes attributes = ComponentAttributes.builder()
		.put(TICKET, ticket.getId())
		.onlyFor(member.getId())
		.build();
```

Anyone else who uses it reads Yui's one refusal, `interactions.refused` in `messages/<locale>/interactions.yml`, in a reply only they see, and the listener is not called, so it needs no check of its own. `onlyFor` also takes a `ComponentCheck` of the event, for a rule other than one member. `JourneyKeys.forSession` makes a journey step's components its participant's, and a [dialog](../dialogs/index.md), hosted or not, or a confirmation is always its user's alone.

## Replies

Inject `Replies` to answer a command or a click in a reply only the one who used it sees, the text in their language, in an embed of its kind:

```java
if (alreadyOpen(member)) {
	replies.warning(event, MESSAGES.already());
	return;
}
```

`success`, `info`, `warning` and `error` take a text; `show` takes an embed you made, such as a list. An interaction that was answered or deferred already gets the reply as a follow-up.

## A note in a direct message

`Replies` answer someone who just did something. To tell a person something out of the blue, inject `DirectNotes`:

```java
notes.send(member.getId(), new MessageCreateBuilder()
		.setEmbeds(embeds.success().setTitle(texts.resolve(MESSAGES.sold(), member)).build())
		.setComponents(ActionRow.of(interactions.createKeyedButton(ButtonStyle.SECONDARY, "receipt", order.getId(), label)))
		.build()).exceptionally(unreachable -> tellThemElsewhere(member));
```

`send` completes with the message's id, for `edit` later, and fails when the person takes no direct messages from Yui. Use keyed buttons and menus, which still work after a restart. A person has one direct message with Yui for all servers they share with it; Yui remembers for 90 days which server sent a note with buttons, so only that server's listener hears of a click. Members' answers in writing belong in a [conversation](../conversations/index.md).

## Picking a language

Inject `LanguagePicker` for the buttons members pick a language with, the same as Yui's `/language` and Onboarding's steps: a button per language, showing its emoji from `languages.yml`, or its name in the reader's language when it has none Discord takes. A plugin's picker qualifies the path with the plugin's id:

```java
List<DiscordLocale> languages = picker.offered(language -> !member.speaks(language));
List<Button> buttons = picker.buttons("language", languages, member, attributes);

@ComponentListener("language")
public void onLanguage(@NotNull Fluctlight member, @NotNull ButtonInteractionEvent event) {
	picker.picked(event).ifPresent(language -> fluctlights.addAdditionalLanguage(member, language));
}
```

`offered` gives the languages `languages.yml` offers that pass the filter, and `picked` the language a button carries. To show a language anywhere else, `LanguageNames` gives its name and emoji by the same rule: `name(language, reader)` in the reader's language, `name(language)` in the server's, for what everyone reads alike, such as a panel.
