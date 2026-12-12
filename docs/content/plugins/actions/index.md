---
title: Actions
description: Offer something a member sets off, such as opening a ticket, for buttons of kept posts and other parts of Yui.
---

An action is something a member sets off: open a ticket, join a room. A plugin offers it once, and the server owner puts it where members find it, such as a button under a [kept post](../../running/posts/index.md#buttons). The plugin writes no button and no listener for it.

## Offering an action

A method with `@Action` offers one. Its name is qualified with the plugin's id, so `@Action("open")` of the plugin `tickets` is `tickets:open`:

```java
@Component
@RequiredArgsConstructor
public class OpenTicket {
	private final DialogService dialogs;

	@Action("open")
	public void open(ActionContext context, Topic input) {
		if (alreadyOpen(context.getMember())) throw new ActionRefusedException(MESSAGES.open().already());

		dialogs.open(context.getInteraction(), context.getMember(), new TicketDialog(input.topic()));
	}
}
```

The method is public and takes an `ActionContext`, then the action's input if it takes one. Yui refuses to start a plugin with an action that is not public, of another shape, or named twice; a name is made of lower-case letters, digits and `-`.

`ActionContext` holds what the action needs to answer:

| | |
| --- | --- |
| `getMember()` | the `Fluctlight` of the member who set it off |
| `getInteraction()` | the interaction to answer: a reply, a deferral, a [dialog](../dialogs/index.md) |
| `getChannel()` | the channel it was set off in |
| `getMessage()` | the message it came from, such as the post, or `null` |

The action answers the interaction itself; one that answers nothing leaves Discord showing that the interaction failed.

## Input

The input is what the server owner writes under `with:`, read into the method's second parameter the way [configuration files](../configuration/index.md) are read:

```java
public record Topic(String topic) {
}
```

```yaml
buttons:
  - action: tickets:open
    with:
      topic: socialismus
```

A setting the type does not have, or a value that does not fit, stops Yui at startup with the file and the path (`plugins/posts/posts/help: help-guide.buttons[0].with.topc`). An action without a second parameter takes no input, and a `with:` given to it is refused the same way.

## Refusing

Who may set off an action is first the server owner's `requires:` of the button, checked with the conditions of [Permissions](../../running/permissions/index.md); a member who fails it is told the failed condition's reason, or that they do not meet what the button asks. Then the action checks its own rules: throw `ActionRefusedException` with the text the member reads, and Yui answers it in a reply only they see. Anything else the action throws is logged, and the member reads that something went wrong.

## Label

A button takes its label from the action: the text `actions.<name>.label` of the plugin's texts, in `messages/<locale>/actions.yml`:

```java
@Messages("tickets.actions")
public interface ActionMessages {
	@NotNull Open open();

	interface Open {
		@Default("Open a ticket")
		@NotNull Message label();

		@Default("You have a ticket open already.")
		@NotNull Message already();
	}
}
```

The server owner may label a button of a post differently in the post's own texts.

## Showing a button that sets off an action

Posts is the first part of Yui that shows such buttons; another plugin may too, through `ActionService`. Bind the button where it is written, keep the binding as long as the button is shown, and run it when the button is pressed:

```java
ActionBinding binding = actions.bind("plugins/rooms/lobby.yml: lobby.buttons[0]", ActionButton.builder()
		.action("tickets:open")
		.with("topic", "socialismus")
		.build());
binding.checked().thenRun(() -> show(texts.resolve(binding.label())));

// when it is pressed
binding.run(ActionContext.of(member, event));
```

While Yui starts, `bind` waits until every plugin has started, since the action may be a plugin's that starts later; `checked()` completes then, and a button that does not hold stops Yui with its place. After the start, `bind` checks at once and throws `IllegalArgumentException`. Close the binding when the button goes. A button made with `InteractionService.createKeyedButton` carries a key, such as its place among the buttons, which comes back with `getKey` after a restart; from it and the message, find the binding again.

A plugin that keeps posts through Posts' `PostService` gives a `Post` its buttons with `button(ActionButton)`, and Posts does the rest.
