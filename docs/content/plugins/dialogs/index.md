---
title: Dialogs
description: Ask a user something over several pages, with forms, menus, Back, Next and a preview, in a reply only they see.
---

A dialog asks one user something over a few pages, in a reply only they see. You write the pages; Yui adds the rest: **Back**, **Next** and **Cancel** under every page, **Fill in** for a page's form, and after the last page a preview with your confirm button. `/embed` of [Posts](../../running/posts/index.md) is one.

A dialog has a state, the answers, which each page reads and fills:

```java
final class Draft {
	String title;
	String text;
	PostStyle style = PostStyle.PRIMARY;
}
```

A page shows an embed and asks through a form, a menu, or both:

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
- `choices` and `chosen` give the page a menu instead, or as well.
- `complete` decides whether **Next** may be used.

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

A dialog lives in memory. It ends when it is confirmed or cancelled, after 15 minutes without a click, since Discord stops letting Yui edit the reply, and when Yui restarts. For something a member must be able to finish days later, use a [journey](../journeys/index.md).
