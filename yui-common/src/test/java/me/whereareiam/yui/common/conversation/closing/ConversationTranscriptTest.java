package me.whereareiam.yui.common.conversation.closing;

import org.junit.jupiter.api.Test;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A transcript's file name says whose conversation it was and when it closed.
 */
class ConversationTranscriptTest {
	private static final ZonedDateTime CLOSED = ZonedDateTime.of(2026, 12, 13, 14, 30, 0, 0, ZoneOffset.UTC);

	@Test
	void theName_IsTheChannelsAndTheTimeItClosed() {
		assertEquals("room-mira-2026-12-13-1430.txt", ConversationTranscript.fileName("Room · Mira", "rooms", CLOSED));
		assertEquals("ticket-socialismus-help-mira-2026-12-13-1430.txt",
				ConversationTranscript.fileName("ticket-Socialismus help-mira", "tickets", CLOSED));
	}

	@Test
	void lettersOfAnyScript_StayInTheName() {
		assertEquals("комната-миша-2026-12-13-1430.txt", ConversationTranscript.fileName("Комната · Миша", "rooms", CLOSED));
	}

	@Test
	void aNameWithoutLetters_GivesThePurpose() {
		assertEquals("rooms-2026-12-13-1430.txt", ConversationTranscript.fileName("· ·", "rooms", CLOSED));
	}
}
