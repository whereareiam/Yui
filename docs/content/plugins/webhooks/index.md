---
title: Webhooks
description: Receive the webhooks an outside service sends, at a path of your plugin's.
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
- `header(name)` finds a header in any case. The body is at most 25 MiB; a larger one is refused before your receiver sees it.
- Check a signature in constant time, `MessageDigest.isEqual`, so its time tells nothing of the secret, and refuse every request while your plugin has no secret.

`<server>` is the name the server has in `settings.yml`, or its id. Each server that has your plugin on receives at its own address, so your receiver hears only its own server's webhooks.

A plugin with several receivers gives each but one a `path()`, lower-case letters, digits and `-`, served at `/webhooks/<server>/<plugin id>/<path>`. Two receivers at one path, or a path of other characters, stop your plugin from starting. Only `POST` reaches a receiver; Yui answers other methods and unknown paths itself.

Test a receiver by calling `receive` with a `new WebhookRequest(headers, body)`.
