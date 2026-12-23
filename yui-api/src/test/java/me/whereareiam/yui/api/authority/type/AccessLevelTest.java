package me.whereareiam.yui.api.authority.type;

import net.dv8tion.jda.api.Permission;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code write} is what writing in a chat means today, and the levels above it build on it.
 */
class AccessLevelTest {
	private static final Set<Permission> CHAT = Set.of(Permission.USE_APPLICATION_COMMANDS, Permission.USE_EXTERNAL_APPLICATIONS,
			Permission.MESSAGE_EXT_STICKER, Permission.MESSAGE_ATTACH_VOICE_MESSAGE, Permission.MESSAGE_SEND_POLLS);

	@Test
	void write_CoversCommandsAppsStickersVoiceMessagesAndPolls() {
		assertTrue(AccessLevel.WRITE.getPermissions().containsAll(CHAT));
		assertFalse(AccessLevel.READ.getPermissions().contains(Permission.USE_APPLICATION_COMMANDS));
	}

	@Test
	void eachLevel_BuildsOnTheOneBelow() {
		assertTrue(AccessLevel.WRITE.getPermissions().containsAll(AccessLevel.READ.getPermissions()));
		assertTrue(AccessLevel.VOICE.getPermissions().containsAll(AccessLevel.WRITE.getPermissions()));
		assertTrue(AccessLevel.MODERATE.getPermissions().containsAll(AccessLevel.VOICE.getPermissions()));
	}
}
