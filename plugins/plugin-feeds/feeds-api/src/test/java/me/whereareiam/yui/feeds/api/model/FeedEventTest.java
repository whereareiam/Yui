package me.whereareiam.yui.feeds.api.model;

import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * An event's sender, by name.
 */
class FeedEventTest {
	@Test
	void theSendersName_IsTheirNameAtTheService_OrNoneWithoutASender() {
		FeedEvent.FeedEventBuilder star = FeedEvent.builder()
				.source(FeedSource.builder().key("github").name("GitHub").build())
				.kind(EventKind.STAR)
				.project(FeedProject.builder().name("whereareiam/Yui").url("https://github.com/whereareiam/Yui")
						.visibility(Visibility.PUBLIC).build());

		assertEquals("asuna", star.sender(FeedSender.builder().name("asuna").build()).build().senderName());
		assertNull(star.sender(null).build().senderName());
	}
}
