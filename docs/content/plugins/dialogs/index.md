---
title: Dialogs
description: Ask a user something over several pages, with forms, menus, Back, Next and a preview in a reply only they see, or on a message of yours saving each answer, or ask them to confirm.
---

A dialog asks one user something over a few pages, in a reply only they see. You write the pages; Yui adds the rest: **Back**, **Next** and **Cancel** under every page, **Fill in** for a page's form, and after the last page a preview with your confirm button. Yui's own [`/embed`](../../running/panels/index.md#embed) and the Settings of [Rooms](../../running/rooms/index.md) are dialogs.

A dialog has a state, the answers, which each page reads and fills:

```java
final class Draft {
	String title;
	String text;
	PanelStyle style = PanelStyle.PRIMARY;
}
```

A page shows an embed and asks through a form, a menu, a member menu, or several:

```java
@Component
@RequiredArgsConstructor
public class TextPage implements DialogPage<Draft> {
	private final TextService texts;
	private final Embeds embeds;

	public MessageEmbed show(Draft draft, Fluctlight user) {
		return embeds.primary().setTitle(texts.resolve(MESSAGES.title(), user)).build();
	}

	public List<DialogField> fields(Draft draft, Fluctlight user) {
		return List.of(DialogField.builder().id("text").label("Text").paragraph(true).required(true).value(draft.text).build());
	}

	public void answered(Draft draft, Map<String, String> values) {
		draft.text = values.get("text");
	}

	public boolean complete(Draft draft) {
		return draft.text != null;
	}
}
```

- `fields` are the inputs of the page's form, at most five; **Fill in** opens it, filled with the answers so far. Leave it out for a page without a form.
- `choices` and `chosen` give the page a menu instead, or as well. The menu takes one option; `most` lets it take several, and then none as well, and `chosen` gets every option picked.
- `people` and `picked` give it a member menu, where the user picks up to that many members of the server, such as others to include; `picked` gets the ids each time the pick changes, an empty list when it is cleared.
- `complete` decides whether **Next** may be used.
- `applies` leaves a page out for some answers: **Back** and **Next** pass over a page that does not apply, and the step count leaves it out.

A page that picks roles only once the user chose to limit something to roles:

```java
public class RolesPage implements DialogPage<Draft> {
	public boolean applies(Draft draft) {
		return draft.rule == Rule.ROLES;
	}

	public List<SelectOption> choices(Draft draft, Fluctlight user) {
		return draft.offered.stream().map(role -> SelectOption.of(role.getName(), role.getId()).withDefault(draft.roles.contains(role.getId()))).toList();
	}

	public int most(Draft draft) {
		return draft.offered.size();
	}

	public void chosen(Draft draft, List<String> values) {
		draft.roles = Set.copyOf(values);
	}

	public boolean complete(Draft draft) {
		return !draft.roles.isEmpty();
	}
}
```

The dialog puts the pages together and says what confirming does:

```java
dialogs.open(interaction.getReplyCallback(), interaction.getFluctlight(), new Dialog<Draft>() {
	public Draft start() { return new Draft(); }
	public List<DialogPage<Draft>> pages() { return List.of(textPage, lookPage); }
	public MessageEmbed preview(Draft draft, Fluctlight user) { return draft.embed(embeds); }
	public String confirmLabel(Draft draft, Fluctlight user) { return "Post"; }
	public CompletableFuture<String> confirm(Draft draft, Fluctlight user) { return post(draft); }
});
```

`open` answers the interaction itself, so do not reply to it or defer it first. `confirm` returns what the user reads afterwards. When it fails, the preview stays with the failure's message above it, so the user can try again or go back.

Only the dialog's user may use its buttons and menu; anyone else is refused (see [Buttons, menus and replies](../components/index.md#who-may-use-a-component)).

A dialog lives in memory. It ends when it is confirmed or cancelled, after 15 minutes without a click, since Discord stops letting Yui edit the reply, and when Yui restarts. For something a member must be able to finish days later, use a [journey](../journeys/index.md), which may host a dialog on its message.

## Hosted dialogs

A hosted dialog asks over the same pages, but on a message you place, and saves every answer as it is given: there is no preview, no confirm button and no **Cancel**, and **Next** on the last page reads **Done**. Interests' pages are one, on the onboarding message and over the reply of `/interests`. It implements `HostedDialog` instead of `Dialog`:

```java
HostedDialog<Picks> dialog = new HostedDialog<>() {
	public Picks start() { return Picks.of(store.load(member)); }
	public List<DialogPage<Picks>> pages() { return List.of(colourPage, sizePage); }
	public CompletableFuture<Void> save(Picks picks, Fluctlight user) { return store.save(user.getId(), picks); }
	public CompletableFuture<Optional<MessageEditData>> done(Picks picks, Fluctlight user) { return finished(user); }
};
DialogHandle handle = dialogs.host(message -> onboarding.show(member, message), user, dialog);
```

- `start` usually reads what was saved before, so the pages open with it.
- `save` runs after every form sent and every pick in a menu, before the page is drawn again, which is drawn from the state as `save` leaves it: read back what was kept and what follows from it, and a page that no longer `applies` is left for the next one that does. When `save` fails, the page stays with the failure's message above it.
- `done` runs on **Done** and returns what the message shows afterwards, or empty to leave it to you, such as a journey step whose next step draws over it.
- `host` takes where the first page goes: `onboarding.show` for a [journey step](../journeys/index.md), or the hook of a click on a reply of yours, `message -> event.getHook().editOriginal(message).submit()`. Every later click draws the dialog on the message clicked.

A hosted dialog lasts as long as its message, so it does not end after 15 minutes: it ends on **Done**, when you call `handle.end()`, such as when the journey it belongs to is cancelled, and when Yui restarts. `host` refuses a dialog none of whose pages applies to its start.

## Confirmations

A confirmation is a dialog without pages: a question before something that cannot be taken back, such as `/yui reload`. It shows its title and text with a confirm button and **Cancel**, and confirming runs `onConfirm`:

```java
dialogs.confirm(interaction.getReplyCallback(), member, Confirmation.builder()
		.title(texts.resolve(MESSAGES.confirmation().title(), member))
		.text(texts.resolve(MESSAGES.confirmation().description(target.getAsMention()), member))
		.onConfirm(() -> clear(target).thenApply(done -> texts.resolve(MESSAGES.cleared(), member)))
		.build());
```

The button reads `Confirm` in the user's language unless `confirmLabel` says otherwise. Like a dialog's `confirm`, `onConfirm` completes with what the user reads afterwards; when it fails, the question stays with the failure's message above it, to try again or cancel. `confirm` answers the interaction itself, like `open`.
