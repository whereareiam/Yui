---
title: Webhooks
description: Receive the webhooks an outside service sends, at a path of your plugin's, and answer those that wait for one.
---

A service such as GitHub tells Yui what happened by sending a webhook, a `POST` with a body. Declare a `WebhookReceiver` bean and Yui serves it while your plugin runs, at `/webhooks/<server>/<plugin id>`, once the server owner gave Yui a `web.port` in `settings.yml` (see [Configuration](../../running/configuration/index.md#settingsyml)).

```java
@Component
@RequiredArgsConstructor
public class GitHubReceiver implements WebhookReceiver {
	private final ObjectProvider<GitHubSettings> settings;

	@Override
	public void receive(@NotNull WebhookRequest request) {
		String signature = request.header("X-Hub-Signature-256").orElse(null);
		if (!signed(settings.getObject().getSecret(), request.getBody(), signature))
			throw new WebhookRefusedException(Reason.UNSIGNED, "Not signed with the App's secret");

		// read request.getBody() and hand the work on
	}
}
```

- The request is answered `202` once `receive` returns. Hand longer work to your `Scheduler` rather than doing it first: the service waits for the answer, and GitHub gives up after ten seconds.
- `WebhookRefusedException` declines it with its reason's status: `UNSIGNED` is `401`, `MALFORMED` is `400`. Anything else `receive` throws is answered `500` and logged, so the service may send it again.
- `header(name)` finds a header in any case. The body is at most 25 MiB; a larger one is refused with `413` before your receiver sees it.
- Check a signature in constant time, `MessageDigest.isEqual`, so its time tells nothing of the secret, and refuse every request while your plugin has no secret.

## Answering

A service that waits for more than a `202` is answered by a `WebhookResponder`, served at the same addresses: its answer has a status, headers and a body.

```java
@Component
@RequiredArgsConstructor
public class ShopResponder implements WebhookResponder {
	private final Orders orders;

	@Override
	public @NotNull CompletionStage<WebhookAnswer> respond(@NotNull WebhookRequest request) {
		if (!signed(request)) throw new WebhookRefusedException(Reason.UNSIGNED, "Not signed with the shop's key");

		return orders.next().thenApply(order -> WebhookAnswer.builder().header("X-Order", order.getId()).json(order.toJson()).build());
	}
}
```

- The answer may come later: a service Yui cannot call leaves a request open, and gets its news as the answer. A waiting request keeps no thread, so hold as many as you need, and complete the stage once there is something to say.
- Yui waits at most 60 seconds, then answers `503`. Answer sooner yourself, with `WebhookAnswer.of(204)` for example: a proxy in front of Yui may close a quiet request before that.
- `WebhookAnswer.of(status)` is an answer without a body. Refusing works as for a receiver, thrown or as the stage's failure.
- The body is at most 1 MiB; `mostBytes()` names another limit. A larger one is refused with `413` before your responder sees it.
- Answer the requests you still hold when your plugin stops, such as in a `@PreDestroy` method, so that their services ask again at once.
- Nothing tells you that a service is gone while its request waited. A service that must not miss a message says that it got it in its next request.

## Paths

`<server>` is the name the server has in `settings.yml`, or its id. Each server that has your plugin on has its own address, so a receiver or responder hears only its own server's requests.

A plugin with several receivers or responders gives each but one a `path()`, lower-case letters, digits and `-`, served at `/webhooks/<server>/<plugin id>/<path>`. Two of them at one path, or a path of other characters, stop your plugin from starting. Only `POST` reaches them; Yui answers other methods and unknown paths itself.

Test a receiver by calling `receive`, and a responder by calling `respond`, with a `new WebhookRequest(headers, body)`.
