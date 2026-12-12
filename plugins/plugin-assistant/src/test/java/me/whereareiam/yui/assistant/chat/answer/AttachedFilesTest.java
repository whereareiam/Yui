package me.whereareiam.yui.assistant.chat.answer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttachedFilesTest {
	@Test
	void onlySmallTextFiles_AreRead() {
		assertTrue(AttachedFiles.readable("latest.log", 50_000));
		assertTrue(AttachedFiles.readable("Notes.TXT", 10));
		assertFalse(AttachedFiles.readable("screenshot.png", 10));
		assertFalse(AttachedFiles.readable("huge.log", AttachedFiles.MOST_BYTES + 1));
	}
}
