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
	private static final FeedSource GITLAB = FeedSource.builder()
			.key("gitlab")
			.name("GitLab")
			.icon("https://gitlab.com/uploads/-/system/group/avatar/9970/project_avatar.png")
			.build();

	private final FeedPublisher feeds;

	@Override
	public void receive(@NotNull WebhookRequest request) {
		GitLabPayload payload = read(request.getBody());

		feeds.publish(FeedEvent.builder()
				.source(GITLAB)
				.kind(EventKind.RELEASE)
				.action(EventAction.PUBLISHED)
				.project(FeedProject.builder().name(payload.project()).url(payload.projectUrl()).visibility(Visibility.PUBLIC).build())
				.sender(FeedSender.builder().name(payload.user()).url(payload.userUrl()).avatar(payload.userAvatar()).build())
				.reference(payload.tag())
				.url(payload.url())
				.summary(payload.description())
				.detail("milestone.title", payload.milestone())
				.build());
	}
}
```

| Field | Means |
| --- | --- |
| `source` | Your service: its key, which `feeds:source` matches, its name, and where its logo is (PNG, JPEG, GIF or WebP), which a route that posts `as: service` signs its posts with. Keep one `FeedSource` for every event, such as `FeedSource.builder().key("gitlab").name("GitLab").icon(logo).build()`. |
| `kind`, `action` | What happened, of the kinds and actions in the [events table](../../running/feeds/index.md#events). A kind without actions takes none; `publish` refuses an action its kind does not have. |
| `project` | Where it happened: its name, which `feeds:project` matches and the post's footer shows, its page, whether it is `PUBLIC` or `PRIVATE`, its own site (`homepage`), which an announcement's download button links, and its `defaultBranch`, so that a merged pull request's post names its base only when it is another. |
| `sender` | Who did it: their name at the service, which `ignored-senders` and `feeds:sender` match, their profile (`url`) and their picture (`avatar`), which head the post. |
| `reference`, `title`, `url` | How the service refers to the subject (`#42`, `v1.2.0`), its title and its page, which head the post. |
| `summary` | The subject's own words, such as a release's notes, in the service's Markdown or HTML; a post shows a short plain excerpt of them. |
| `labels` | An issue's, a pull request's or a discussion's labels, by name, which a post shows beside the project below it. |
| `previous`, `changes` | For a release: how the service refers to the release before it, and the page of the changes since, which an announcement links. Leave them out when the service shows no such page. |
| `branch`, `commits`, `head` | A push's branch, its commits and the commit the branch points to afterwards, which a force-push's post names; a failed workflow's branch; a pull request's own branch. A push is `pushed`, or `forced` when it rewrote the branch's history. |
| `base` | The branch a pull request merges into, which the post of a merged one names. |
| `details` | Anything else the service told, by a dotted path of your choice, which an embed inserts under your source's key: `{gitlab.milestone.title}`. Feeds' own sources hand on everything their service sent, each value by its path in the JSON, a list's values joined with `, `. |

`publish` returns at once: Feeds routes the event on a lane of its own, one at a time in the order they came. Use a webhook (see [Webhooks](../webhooks/index.md)) for a service that sends them, or your `Scheduler` to look at one that does not, remembering in a table of yours what you already handed on.
