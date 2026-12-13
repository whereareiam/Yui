package me.whereareiam.yui.feeds.source;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks a webhook's signature against its body and secret.
 */
class WebhookSignatureTest {
	private static final byte[] BODY = "Hello, World!".getBytes(StandardCharsets.UTF_8);

	@Test
	void theSignature_IsGitHubsExample() {
		assertEquals("757107ea0eb2509fc211221cce984b8a37570b6d7586c22c46f4379c8b043e17",
				WebhookSignature.sign("It's a Secret to Everybody", BODY));
	}

	@Test
	void aSignatureOfTheBodyUnderTheSecret_Matches_InAnyCase() {
		String signature = WebhookSignature.sign("secret", BODY);

		assertTrue(WebhookSignature.matches("secret", BODY, signature));
		assertTrue(WebhookSignature.matches("secret", BODY, signature.toUpperCase()));
	}

	@Test
	void anotherSecret_AnotherBody_NoSignature_OrNoSecret_DoNotMatch() {
		String signature = WebhookSignature.sign("secret", BODY);

		assertFalse(WebhookSignature.matches("other", BODY, signature));
		assertFalse(WebhookSignature.matches("secret", "Hello".getBytes(StandardCharsets.UTF_8), signature));
		assertFalse(WebhookSignature.matches("secret", BODY, null));
		assertFalse(WebhookSignature.matches("", BODY, signature));
	}
}
