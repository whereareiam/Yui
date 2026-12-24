---
title: Panels
description: Keep a message in a channel with fixed texts or embeds you draw, give it buttons and menus that run actions, and show one in a reply.
---

A panel is a message Yui keeps in a channel for you: it posts it, edits it in place when what it shows changed and leaves it alone otherwise, posts it again when someone deleted it, moves it when its channel changes, and takes it up again after a restart. Server owners write panels in [`panels/`](../../running/panels/index.md); a plugin keeps its own through `PanelService`, such as one per voice room or per ticket, by the hundred if it needs to.

## Keeping a panel

Inject `PanelService` and keep a `Panel`: an id of your choice, the channel, how it is placed, what it shows and its controls.

```java
@Component
@RequiredArgsConstructor
public class WinterPanel {
	private final PanelService panels;

	public void show(long announcements) {
		panels.keep(Panel.builder()
				.id("winter")
				.channel(announcements)
				.placement(Panel.Placement.pinned())
				.content(PanelTexts.builder()
						.title(MESSAGES.winter().title())
						.description(MESSAGES.winter().description())
						.translate(true)
						.build())
				.control(ActionButton.builder().action("events:join").build())
				.build());
	}
}
```

Keep it again with changes whenever they happen; an unchanged panel costs nothing. `drop(id)` stops keeping it and deletes its message. `panels()` lists the panels your plugin keeps.

Your ids are qualified with your plugin's id, so `winter` of the plugin `events` is `events:winter`: you never meet another plugin's panels or those of `panels/`. When your plugin stops, its panels are let go, not deleted: their messages stay, their controls answer that they are not available, and keeping them again after the start takes them up where they are.

## What it shows

`PanelTexts` are fixed texts, each a `Message` in every language Yui has: `title`, `description`, `image` (an image's link), a `style`, an `Embed` such as `Embed.of("info")`, and `translate`, which adds **Read in my language** last. Yui shows them in the server's language; a text the installation has not written is left out, and a panel needs a title or a description to be posted.

A live panel, such as a room's settings or a ticket's state, draws its own embeds with `PanelDrawing`. Yui calls it each time it draws the panel: when it is kept, on `redraw` and after a restart.

```java
panels.keep(Panel.builder()
		.id("room-" + room.getIdLong())
		.channel(room.getIdLong())
		.placement(Panel.Placement.pinned())
		.content((PanelDrawing) () -> List.of(embeds.info()
				.setTitle(room.getName())
				.addField(texts.resolve(MESSAGES.limit()), String.valueOf(limit(room)), true)
				.build()))
		.build());

// the room changed
panels.redraw("room-" + room.getIdLong());
```

A drawing returns one to ten embeds. Yui edits the message only when what it draws changed. A panel's messages never notify anyone: mentions in its embeds show, but ping nobody.

## Placement

| | |
| --- | --- |
| `Panel.Placement.kept()` | One message, edited in place. The default. |
| `Panel.Placement.pinned()` | The same, and pinned in its channel. |
| `Panel.Placement.newest(after, quiet)` | Kept at the bottom of a busy channel: once `after` messages came after it and the channel was quiet for `quiet`, it is posted again at the bottom. `newest()` takes 15 messages and 2 minutes. |

A panel in a thread that is archived or locked is left alone: Yui neither posts it anew nor edits it, and its controls still work where Discord lets members use them. Once the thread is open again, the next `keep` or `redraw` edits it.

## Controls

A panel's controls are buttons and menus, each setting off an [action](../actions/index.md), yours or another plugin's, and each with its own `requires:` list, checked before the action's own refusal:

```java
Requirements owner = reader.parse("- audience: room-owner", Requirements.class);

Panel.builder()
		// ...
		.control(ActionButton.builder().action("rooms:lock").requires(owner).build())
		.control(ActionMenu.builder()
				.action("rooms:limit")
				.input("limit")
				.option(new ActionMenu.Option("2", MESSAGES.limit().two()))
				.option(new ActionMenu.Option("5", MESSAGES.limit().five()))
				.requires(owner)
				.build())
		.control(ActionPicker.builder()
				.action("rooms:invite")
				.input("members")
				.target(EntitySelectMenu.SelectTarget.USER)
				.max(10)
				.build())
		.build();
```

| Control | The action receives |
| --- | --- |
| `ActionButton` | its `with` |
| `ActionMenu` | its `with`, and the chosen option's value under `input`: one value, or a list when `max` is above 1 |
| `ActionPicker` | its `with`, and the picked members', roles' or channels' ids under `input`: one id, or a list when `max` is above 1 |

A button is blurple; its `style` makes it grey (`PanelButtonStyle.SECONDARY`), green (`SUCCESS`) or red (`DANGER`).

Buttons stand side by side, five to a row; each menu and picker takes a row of its own; a message holds five rows. A label of the control's own (`label`, a menu's placeholder) replaces the action's when the installation wrote it.

Controls keep working after a restart: a click finds the panel by its message and the control by its place among the panel's controls. `keep` checks every control after Yui started and throws `IllegalArgumentException` for one that names no action or whose input or requirements do not fit; while Yui starts, the panel is posted once every plugin started, and such a control stops Yui.

## A panel in a reply

Some panels depend on who looks: a ticket has one **Manage** button, and what it shows depends on the member who pressed it. Answer the action with `reply`: the panel goes into a reply only that member sees, in their language, with controls bound like a kept panel's.

```java
@Action("manage")
public void manage(ActionContext context, Ticket input) {
	Panel.PanelBuilder panel = Panel.builder().id("manage-" + input.getId()).content(drawing(input));
	if (staff(context.getMember())) panel.control(ActionButton.builder().action("tickets:close").with("ticket", input.getId()).build());

	panels.reply(context.getInteraction(), context.getMember(), panel.build());
}
```

Such a panel is not kept: its channel and placement are not read, it carries no translate button, and its controls answer for as long as Discord shows the reply, 15 minutes, and not after a restart.
