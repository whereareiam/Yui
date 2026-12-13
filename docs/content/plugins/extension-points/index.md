---
title: Extension points
description: Let the plugins that depend on yours bring beans of a type you offer, and read them while they run.
---

A plugin can offer the plugins that depend on it a place to plug in, such as kinds of ticket that a Tickets plugin opens. It declares a `PluginCollection` of the type, and Yui fills it with the beans of that type of every plugin depending on it: a dependent's beans arrive when it starts and leave when it stops. Neither plugin registers anything itself.

## Offering a collection

The type lives in the plugin's own `-api`, in a package it exports, so dependents can implement it:

```kotlin
yuiPlugin {
    id.set("tickets")
    main.set("com.example.tickets.Tickets")
    exports.add("com.example.tickets.api")
}
```

```java
public interface TicketKind {
	@NotNull String name();
}
```

The collection is a bean of the plugin's own context, which it injects where it reads it:

```java
@Configuration
public class TicketKinds {
	@Bean
	public PluginCollection<TicketKind> ticketKinds() {
		return new PluginCollection<>(TicketKind.class);
	}
}
```

```java
@Component
@RequiredArgsConstructor
public class TicketMenu {
	private final PluginCollection<TicketKind> kinds;

	public List<String> options() {
		return kinds.all().stream()
				.map(kind -> kind.getPlugin() + ":" + kind.getBean().name())
				.toList();
	}
}
```

`all()` gives what the running dependents bring, each with the id of the plugin it came from, so names from two plugins never clash: the plugins in the order they started, each plugin's beans in the order of its context (`@Order`). Read it each time it is needed rather than keeping a copy, since plugins start and stop while Yui runs.

## Bringing beans

A plugin names the offering plugin among its dependencies and declares beans of the type:

```kotlin
yuiPlugin {
    id.set("faq")
    main.set("com.example.faq.Faq")
    dependencies.add("tickets")
}
```

```java
@Component
public class QuestionKind implements TicketKind {
	@Override
	public @NotNull String name() {
		return "question";
	}
}
```

An offering plugin the dependent can also do without is listed under `optionalDependencies` instead, and the beans of its type carry `@WithPlugin("tickets")`: they exist only while Tickets runs, and their classes, which use Tickets' API, are not loaded without it. See [Tools for Assistant's agents](../assistant-tools/index.md) for one.

Only a plugin's own beans are collected, and only into the collections of the plugins it depends on directly. The offering plugin's own beans of the type, which its dependents also see, are not in its collection; a plugin depending on Faq brings nothing to Tickets unless it depends on Tickets too.

A plugin never calls `register` or `unregister` on a collection: Yui does, as each dependent starts and stops. In Yui's own repository `verifyRegistration` refuses such a call outside a plugin part.
