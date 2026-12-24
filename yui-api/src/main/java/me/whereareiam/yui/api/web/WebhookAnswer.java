package me.whereareiam.yui.api.web;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What a {@link WebhookResponder} answers: a status, headers and a body, each empty unless given; the status is
 * {@code 200}.
 *
 * <pre>{@code
 * WebhookAnswer.builder().header("X-Signature", signature).json("{\"open\":true}").build();
 * WebhookAnswer.of(401);
 * }</pre>
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class WebhookAnswer {
	private final int status;
	private final @NotNull Map<String, String> headers;
	private final byte @NotNull [] body;

	/**
	 * @param status a status, 200 to 599
	 * @return an answer of the status alone
	 */
	public static @NotNull WebhookAnswer of(int status) {
		return builder().status(status).build();
	}

	/**
	 * @return an answer to fill in
	 */
	public static @NotNull Builder builder() {
		return new Builder();
	}

	/**
	 * Fills in an answer.
	 */
	public static final class Builder {
		private final Map<String, String> headers = new LinkedHashMap<>();
		private int status = 200;
		private byte[] body = new byte[0];

		/**
		 * @param status the status, 200 to 599
		 * @return this builder
		 * @throws IllegalArgumentException for any other number
		 */
		public @NotNull Builder status(int status) {
			if (status < 200 || status > 599) throw new IllegalArgumentException("An answer has a status of 200 to 599, not " + status);

			this.status = status;

			return this;
		}

		/**
		 * @param name  a header's name
		 * @param value its value
		 * @return this builder
		 */
		public @NotNull Builder header(@NotNull String name, @NotNull String value) {
			headers.put(name, value);

			return this;
		}

		/**
		 * @param body the body, whose type a {@code Content-Type} header names
		 * @return this builder
		 */
		public @NotNull Builder body(byte @NotNull [] body) {
			this.body = body.clone();

			return this;
		}

		/**
		 * @param json a body of JSON, with its {@code Content-Type}
		 * @return this builder
		 */
		public @NotNull Builder json(@NotNull String json) {
			return header("Content-Type", "application/json").body(json.getBytes(StandardCharsets.UTF_8));
		}

		/**
		 * @return the answer
		 */
		public @NotNull WebhookAnswer build() {
			return new WebhookAnswer(status, Map.copyOf(headers), body);
		}
	}
}
