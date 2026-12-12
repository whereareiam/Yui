---
title: Actions
description: Offer something a member sets off, such as opening a ticket, for the buttons and menus of panels and other parts of Yui.
---

An action is something a member sets off: open a ticket, join a room. A plugin offers it once, and the server owner puts it where members find it, such as a button under a [panel](../../running/panels/index.md#buttons); a plugin's own [panels](../panels/index.md) set off actions the same way. The plugin writes no button and no listener for it.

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
| `getMessage()` | the message it came from, such as the panel, or `null` |
| `openForm(title, components)` | answers with a form whose values come back to the action; see [Forms](#forms) |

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

A setting the type does not have, or a value that does not fit, stops Yui at startup with the file and the path (`panels/help: help-guide.buttons[0].with.topc`). An action without a second parameter takes no input, and a `with:` given to it is refused the same way.

A menu adds the chosen option's value to the input under the field it names, and a picker the ids of the members, roles or channels picked; a list of them when it takes more than one. Each option of a menu is read into the type when the menu is bound, so an option the action does not take is refused then, with its place (`options[1].with.limit`).

## Forms

An action set off by a button or menu may answer with a form, such as asking why a ticket closes. Its values come back to the same action on a second run, in its input by the ids of the form's fields, beside the control's `with`, and after the control's `requires:` was checked again:

```java
public record Close(long ticket, String reason) {
}

@Action("close")
public void close(ActionContext context, Close input) {
	if (input.reason() == null) {
		TextInput reason = TextInput.create("reason", TextInputStyle.PARAGRAPH).build();
		context.openForm(texts.resolve(MESSAGES.close().title(), context.getMember()), List.of(Label.of("Reason", reason))).queue();
		return;
	}

	tickets.close(input.ticket(), input.reason());
	context.getInteraction().reply("Closed.").setEphemeral(true).queue();
}
```

`canOpenForm()` says whether the run may open one: the run a form's values set off may not, nor may an action set off elsewhere than by a panel's control.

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

The server owner may label a button of a panel differently in the panel's own texts.

## Showing a control that sets off an action

A [panel](../panels/index.md) is the way to show controls that set off actions: give it `ActionButton`s, `ActionMenu`s and `ActionPicker`s, and Yui binds, draws and runs them. Underneath, `ActionService` binds a control where it is written, the binding is kept as long as the control is shown, and it runs when the control is used:

```java
ActionBinding binding = actions.bind("plugins/rooms/lobby.yml: lobby.buttons[0]", ActionButton.builder()
		.action("tickets:open")
		.with("topic", "socialismus")
		.build());
binding.checked().thenRun(() -> show(texts.resolve(binding.label())));

// when it is used
binding.run(ActionContext.of(member, event));
```

While Yui starts, `bind` waits until every plugin has started, since the action may be a plugin's that starts later; `checked()` completes then, and a control that does not hold stops Yui with its place. After the start, `bind` checks at once and throws `IllegalArgumentException`. Close the binding when the control goes. A button made with `InteractionService.createKeyedButton`, or a menu made with `createKeyedStringSelectMenu` or `createKeyedEntitySelectMenu`, carries a key, such as its place among the controls, which comes back with `getKey` after a restart; from it and the message, find the binding again.
