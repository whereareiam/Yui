package me.whereareiam.yui.api.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * A {@link me.whereareiam.yui.api.web.WebhookReceiver} declines a request, which Yui answers with the status of its
 * reason, and the service may send it again.
 *
 * <pre>{@code
 * if (!signature.matches(request)) throw new WebhookRefusedException(Reason.UNSIGNED, "The signature does not match");
 * }</pre>
 */
@Getter
public class WebhookRefusedException extends RuntimeException {
	private final @NotNull Reason reason;

	/**
	 * @param reason why it is refused
	 * @param message what is logged
	 */
	public WebhookRefusedException(@NotNull Reason reason, @NotNull String message) {
		super(message);
		this.reason = reason;
	}

	/**
	 * Why a request was refused, and the status it is answered with.
	 */
	@Getter
	@RequiredArgsConstructor
	public enum Reason {
		/**
		 * It is not signed by who the receiver trusts: {@code 401}.
		 */
		UNSIGNED(401),

		/**
		 * The receiver cannot read it: {@code 400}.
		 */
		MALFORMED(400);

		/**
		 * The status of the answer.
		 */
		private final int status;
	}
}
