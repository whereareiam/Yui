package me.whereareiam.yui.common.config.provider;

import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.api.model.config.channels.DeclaredCategory;
import me.whereareiam.yui.api.model.config.channels.DeclaredChannel;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.api.type.authority.DeclaredChannelType;
import me.whereareiam.yui.common.config.ConfiguraConfiguration;
import me.whereareiam.yui.common.config.template.ChannelsTemplate;
import net.dv8tion.jda.api.Permission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code channels.yml} as Yui reads it: the defaults, categories and channels in the file's order, access entries with
 * their levels and permissions, and the checks that stop a broken file.
 */
class ChannelsProviderTest {
	@TempDir
	Path folder;

	private Configura configura;

	@BeforeEach
	void setUp() {
		configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
	}

	@Test
	void noFile_KeepsNoChannelAndLetsOperatorsConfirm() {
		Channels channels = read();

		assertTrue(channels.getCategories().isEmpty());
		assertTrue(channels.getChannels().isEmpty());
		assertNull(channels.getConfirmations());
		assertEquals(10, channels.getMassTake());
		assertEquals(3600, channels.getCheckEvery().getSeconds());
		assertEquals(1, channels.getConfirmers().getConditions().items().size());
	}

	@Test
	void aFile_IsReadInItsOrderWithItsAccess() throws IOException {
		write("""
				confirmations: yui-confirmations
				mass-take: 3
				check-every: 30m
				categories:
				  staff:
				    access:
				      - level: moderate
				        requires: [ { audience: moderator } ]
				    channels:
				      yui-confirmations: {}
				  socialismus:
				    access:
				      - level: read
				        requires: [ { language: ru } ]
				    channels:
				      s-news:
				        type: announcement
				      s-help-ru:
				        access:
				          - level: write
				            requires:
				              - language: ru
				            allow: [MESSAGE_MANAGE]
				            deny: [MESSAGE_ATTACH_FILES]
				      s-open:
				        access: []
				channels:
				  rules: {}
				""");

		Channels channels = read();

		assertEquals("yui-confirmations", channels.getConfirmations());
		assertEquals(3, channels.getMassTake());
		assertEquals(1800, channels.getCheckEvery().getSeconds());
		assertEquals(List.of("staff", "socialismus"), List.copyOf(channels.getCategories().keySet()));

		DeclaredCategory socialismus = channels.getCategories().get("socialismus");
		assertEquals(List.of("s-news", "s-help-ru", "s-open"), List.copyOf(socialismus.getChannels().keySet()));
		assertEquals(DeclaredChannelType.ANNOUNCEMENT, socialismus.getChannels().get("s-news").getType());
		assertNull(socialismus.getChannels().get("s-news").getAccess());
		assertEquals(List.of(), socialismus.getChannels().get("s-open").getAccess());

		DeclaredChannel help = socialismus.getChannels().get("s-help-ru");
		assertEquals(DeclaredChannelType.TEXT, help.getType());
		AccessEntry write = help.getAccess().getFirst();
		assertEquals(AccessLevel.WRITE, write.getLevel());
		assertEquals(Set.of(Permission.MESSAGE_MANAGE), write.getAllow());
		assertEquals(Set.of(Permission.MESSAGE_ATTACH_FILES), write.getDeny());
		assertEquals(1, write.getRequires().getConditions().items().size());

		assertEquals(List.of("rules"), List.copyOf(channels.getChannels().keySet()));
		ChannelsProvider.check(channels);
	}

	@Test
	void aChannelKeyTwice_StopsTheFile() throws IOException {
		write("""
				categories:
				  first:
				    channels:
				      help: {}
				channels:
				  help: {}
				""");

		IllegalStateException failure = assertThrows(IllegalStateException.class, () -> ChannelsProvider.check(read()));
		assertTrue(failure.getMessage().contains("channels.help"), failure.getMessage());
	}

	@Test
	void aKeyThatIsNoKey_StopsTheFile() throws IOException {
		write("""
				categories:
				  Socialismus: {}
				""");

		IllegalStateException failure = assertThrows(IllegalStateException.class, () -> ChannelsProvider.check(read()));
		assertTrue(failure.getMessage().contains("categories.Socialismus"), failure.getMessage());
	}

	@Test
	void confirmationsNamingNoChannel_StopsTheFile() throws IOException {
		write("confirmations: nowhere\n");

		assertThrows(IllegalStateException.class, () -> ChannelsProvider.check(read()));
	}

	@Test
	void confirmationsByChannelId_IsKept() throws IOException {
		write("confirmations: \"123456789012345678\"\n");

		ChannelsProvider.check(read());
	}

	private Channels read() {
		return configura.merge(folder.resolve("channels").toString(), new ChannelsTemplate(configura).supply(new Channels()));
	}

	private void write(String content) throws IOException {
		Files.writeString(folder.resolve("channels.yml"), content);
	}
}
