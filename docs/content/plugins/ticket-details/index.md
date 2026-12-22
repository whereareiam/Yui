---
title: Details of a ticket's openers
description: Show a ticket's helpers what your plugin knows of the members who opened it.
---

A plugin that knows something of a member which helps the people who answer their [tickets](../../running/tickets/index.md), such as their account at a project or their licence, shows it under **Manage** of the ticket. Only the ticket's helpers read it there; its openers do not.

Compile against Tickets' API, and list Tickets among your plugin's optional dependencies, so the plugin also runs where Tickets is not installed:

```kotlin
dependencies {
    compileOnly("me.whereareiam.yui:tickets-api:<version>")
}

yuiPlugin {
    optionalDependencies.add("tickets")
}
```

Declare a bean of `OpenerDetail`, with `@WithPlugin("tickets")` so it exists only while Tickets runs:

```java
@Component
@WithPlugin("tickets")
@RequiredArgsConstructor
public class LicenceDetail implements OpenerDetail {
	private static final LicenceMessages MESSAGES = new GeneratedLicenceMessages();

	private final LicenceStore licences;

	@Override
	public @NotNull Message name() {
		return MESSAGES.licence();
	}

	@Override
	public @NotNull Optional<String> value(long opener, @NotNull Fluctlight reader) {
		return licences.find(opener).map(Licence::getName);
	}
}
```

- `name` heads the detail, and each opener it is known of gets a line below: their mention and the value, in Discord's markdown. A detail known of no opener is not shown.
- `value` is asked each time a helper opens **Manage**, while they wait: answer from what your plugin keeps, not by asking a service.
- `reader` is the helper, in whose language the value is written.

Tickets started or switched on after your plugin shows its details after `/yui plugin reload <your plugin>`.
