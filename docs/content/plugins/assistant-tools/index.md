---
title: Tools for Assistant's agents
description: Offer a tool that Assistant's AI agents may call, such as opening a ticket.
---

A plugin can give [Assistant](../../running/assistant/index.md)'s agents a tool of its own. An agent calls it while it answers, when its entry in `agents/` names it as `<plugin id>:<name>`, such as `tickets:open_ticket`.

Depend on Assistant and its API:

```kotlin
dependencies {
    compileOnly("me.whereareiam.yui:assistant-api:<version>")
}

yuiPlugin {
    dependencies.add("assistant")
}
```

Write the tool:

```java
@Component
@RequiredArgsConstructor
public final class OpenTicketTool implements AssistantTool {
    private final TicketService tickets;

    public String name() { return "open_ticket"; }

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

That is all: the tool is a bean of your plugin, and Yui hands it to Assistant as your plugin starts and takes it away as it stops (see [Extension points](../extension-points/index.md)). Your plugin registers nothing itself. One plugin's tools need different names; two of one name make an agent's answer that offers it fail.
