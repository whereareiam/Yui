package me.whereareiam.yui.adapter.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tells a request's method apart.
 */
class RequestMethodTest {
	@Test
	void post_IsPost_AndEveryOtherIsOther() {
		assertEquals(RequestMethod.POST, RequestMethod.of("POST"));
		assertEquals(RequestMethod.OTHER, RequestMethod.of("GET"));
		assertEquals(RequestMethod.OTHER, RequestMethod.of("OTHER"));
	}
}
