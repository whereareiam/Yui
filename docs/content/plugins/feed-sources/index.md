---
title: Feed sources
description: Hand Feeds the events of another service, so its routes post them like GitHub's.
---

[Feeds](../../running/feeds/index.md) posts events by the routes the server owner set; where they come from is a source. A source is a plugin that depends on `feeds` and hands it events through `FeedPublisher`; the routes, conditions, digests and posts are Feeds' and take its events like any other's.

```kotlin
// build.gradle.kts
dependencies {
    compileOnly("me.whereareiam.yui:feeds-api:<version>")
}

yuiPlugin {
    id.set("feeds-gitlab")
    main.set("me.example.feeds.gitlab.GitLabFeed")
    dependencies.add("feeds")
}
```

```java
@Component
@RequiredArgsConstructor
public class GitLabReceiver implements WebhookReceiver {
	private final FeedPublisher feeds;

	@Override
	public void receive(@NotNull WebhookRequest request) {
		GitLabPayload payload = read(request.getBody());

		feeds.publish(FeedEvent.builder()
				.source("gitlab")
				.kind(EventKind.RELEASE)
				.action(EventAction.PUBLISHED)
				.project(FeedProject.builder().name(payload.project()).url(payload.projectUrl()).visibility(Visibility.PUBLIC).build())
				.sender(payload.user())
				.reference(payload.tag())
				.url(payload.url())
				.summary(payload.description())
				.build());
	}
}
```

| Field | Means |
| --- | --- |
| `source` | Your source's name, which `feeds:source` matches. |
| `kind`, `action` | What happened, of the kinds and actions in the [events table](../../running/feeds/index.md#events). A kind without actions takes none; `publish` refuses an action its kind does not have. |
| `project` | Where it happened: its name, which `feeds:project` matches, its page, whether it is `PUBLIC` or `PRIVATE`, and its own site (`homepage`), which an announcement's download button links. |
| `sender` | Who did it, by their name at the service; `ignored-senders` and `feeds:sender` match it. |
| `reference`, `title`, `url` | How the service refers to the subject (`#42`, `v1.2.0`), its title and its page, which head the post. |
| `summary` | The subject's own words, such as a release's notes; a post shows the first of them. |
| `previous`, `changes` | For a release: how the service refers to the release before it, and the page of the changes since, which an announcement links. Leave them out when the service shows no such page. |
| `branch`, `commits` | A push's branch and commits, a failed workflow's branch. |

`publish` returns at once: Feeds routes the event on a lane of its own, one at a time in the order they came. Use a webhook (see [Webhooks](../webhooks/index.md)) for a service that sends them, or your `Scheduler` to look at one that does not, remembering in a table of yours what you already handed on.
