package me.whereareiam.yui.api.web;

import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.concurrent.CompletionStage;

/**
 * Answers the requests an outside service sends to Yui with a status, headers and a body of its own, at once or once it
 * has something to say: a service that cannot be called itself leaves a request open and gets its news as the answer. A
 * plugin declares one as a bean, served like every {@link WebhookHandler}.
 *
 * <pre>{@code
 * @Component
 * public class Orders implements WebhookResponder {
 *     @Override
 *     public CompletionStage<WebhookAnswer> respond(@NotNull WebhookRequest request) {
 *         if (!signature.matches(request)) throw new WebhookRefusedException(Reason.UNSIGNED, "Not the shop's signature");
 *
 *         return orders.next().thenApply(order -> WebhookAnswer.builder().json(order.toJson()).build());
 *     }
 * }
 * }</pre>
 *
 * <p>Only {@code POST} requests reach it, with a body of at most {@link #mostBytes()}. A request waits without a thread
 * until the stage completes, for at most {@link #LONGEST_WAIT}, after which it is answered with {@code 503}. A request
 * it declines throws {@link me.whereareiam.yui.api.exception.WebhookRefusedException}, or completes with it; any other
 * failure is answered with {@code 500}. A plugin completes the requests it holds as it stops.</p>
 */
public non-sealed interface WebhookResponder extends WebhookHandler {
	/**
	 * How long a request may wait for its answer.
	 */
	Duration LONGEST_WAIT = Duration.ofSeconds(60);

	/**
	 * @return the largest body it takes, in bytes; a larger one is answered with {@code 413} before it is asked
	 */
	default int mostBytes() {
		return 1024 * 1024;
	}

	/**
	 * @param request what the service sent
	 * @return completes with the answer; the service may have gone by then, which nothing tells
	 * @throws me.whereareiam.yui.api.exception.WebhookRefusedException when it declines the request
	 */
	@NotNull CompletionStage<WebhookAnswer> respond(@NotNull WebhookRequest request);
}
