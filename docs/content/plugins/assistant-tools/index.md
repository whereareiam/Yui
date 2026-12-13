---
title: Tools for Assistant's agents
description: Offer a tool that Assistant's AI agents may call, such as opening a ticket.
---

A plugin can give [Assistant](../../running/assistant/index.md)'s agents a tool of its own. An agent calls it while it answers, when its entry in `agents/` names it as `<plugin id>:<name>`, such as `tickets:open`.

Compile against Assistant's API, and list Assistant among your plugin's optional dependencies, so the plugin also runs where Assistant is not installed:

```kotlin
dependencies {
    compileOnly("me.whereareiam.yui:assistant-api:<version>")
}

yuiPlugin {
    optionalDependencies.add("assistant")
}
```

Write the tool, with `@WithPlugin("assistant")` so it exists only while Assistant runs:

```java
@Component
@WithPlugin("assistant")
@RequiredArgsConstructor
public final class OpenTicketTool implements AssistantTool {
    private final TicketService tickets;

    public String name() { return "open"; }

    public String description() { return "Opens a ticket for the member, when they ask for staff help."; }

    public List<ToolParameter> parameters() {
        return List.of(ToolParameter.text("subject", "What the ticket is about"));
    }

    public String run(ToolCall call) {
        String subject = call.getArguments().text("subject");
        if (subject.isBlank()) throw new ToolMistakeException("subject must not be empty.");

        Ticket ticket = tickets.open(call.getContext().getMember(), subject);
        return "Opened " + ticket.getChannel().getAsMention() + ".";
    }
}
```

- `parameters()` says what the model passes: `ToolParameter.text`, `optionalText`, `whole` and `texts`. `call.getArguments()` reads them; one that is missing or of another kind is answered to the model, which may try again.
- `call.getContext()` is the message the agent answers: the agent's name, the message with its channel, and its author as a member.
- `run` runs off Discord's thread, so it may wait for Discord or the database.
- Throw `ToolMistakeException` for a mistake the model can correct; its message goes to the model. Any other exception ends the answer.
- What `run` returns is what the model reads; keep it short and plain.
- The model knows the tool by its id with an underscore for the colon, `tickets_open`, so the tools of two plugins never clash.

A tool that changes something for the member, such as opening a ticket, acts only for `call.getContext().getMember()`, the author of the message, and takes no member from the model. Assistant has no step of its own that asks the member before a tool runs, so the description tells the model to ask first and call the tool only after the member said yes.

That is all: the tool is a bean of your plugin, and Yui hands it to Assistant as your plugin starts and takes it away as it stops (see [Extension points](../extension-points/index.md)). Your plugin registers nothing itself. One plugin's tools need different names; two of one name make an agent's answer that offers it fail.

Without Assistant, Yui never loads the tool's class, since `@WithPlugin` is decided from the class's annotations alone, and the rest of your plugin runs as usual. Your plugin starts after Assistant when both are installed; when Assistant stops, your plugin stops with it and starts again without the tool. Assistant installed or switched on while your plugin already runs reaches it once your plugin is reloaded (`/yui plugin reload <id>`). Keep every class that uses Assistant's API behind `@WithPlugin`, and let no other class of your plugin refer to them.

## Tools of Yui's own plugins

| Tool | Parameters | Does |
| --- | --- | --- |
| `tickets:open` | `topic` (optional), `description` | opens a [ticket](../../running/tickets/index.md#opening-through-assistant) for the member who wrote, about the topic, or the one suggested where they wrote, as `/ticket` does |
| `interests:pick` | `group`, `add`, `remove` | changes the member's [picks](../../running/interests/index.md#picking-through-assistant) in one group shown to them, as `/interests` does |
