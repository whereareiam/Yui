package me.whereareiam.yui.installation.server;

import me.whereareiam.yui.installation.api.model.Server;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ServerAdmissionTest {
	@TempDir
	private Path data;

	@Test
	void theHostsOwnServer_KeepsItsDataInYuisFolder() {
		Server host = everyone().admitted(1).orElseThrow();

		assertTrue(host.isHost());
		assertEquals(data, host.getData());
	}

	@Test
	void aNamedServer_HasItsFilesOverTheSharedOnes_InTheFolderOfItsName() {
		Server friends = everyone().admitted(2).orElseThrow();

		assertFalse(friends.isHost());
		assertEquals("friends", friends.getName());
		assertEquals(data.resolve("servers/friends"), friends.getData());
		assertEquals(List.of(data, data.resolve("servers/friends")), friends.getFiles().getLayers());
	}

	@Test
	void anyOtherServer_IsServedUnderItsId() {
		assertEquals("3", everyone().admitted(3).orElseThrow().getName());
	}

	@Test
	void whereOnlyListedServersAreAdmitted_AnyOtherIsNot() {
		ServerAdmission admission = admission("""
				guild: "1"
				admit: listed
				servers:
				  friends: "2"
				""");

		assertTrue(admission.admitted(1).isPresent());
		assertTrue(admission.admitted(2).isPresent());
		assertTrue(admission.admitted(3).isEmpty());
	}

	@Test
	void aServerOfTwoNames_IsRefused() {
		ServerAdmission admission = admission("""
				guild: "1"
				servers:
				  friends: "2"
				  others: "2"
				""");

		assertThrows(IllegalStateException.class, () -> admission.admitted(2));
	}

	private ServerAdmission everyone() {
		return admission("""
				guild: "1"
				servers:
				  friends: "2"
				""");
	}

	private ServerAdmission admission(String settings) {
		return new ServerAdmission(new SettingsFile(data).write(settings), data);
	}
}
