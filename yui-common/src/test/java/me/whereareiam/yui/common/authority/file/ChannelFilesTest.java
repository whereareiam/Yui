package me.whereareiam.yui.common.authority.file;

import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.authority.type.DeclaredChannelType;
import me.whereareiam.yui.api.channel.model.config.AuthoritySettings;
import me.whereareiam.yui.api.channel.model.config.Channels;
import me.whereareiam.yui.api.channel.model.config.DeclaredCategory;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.authority.config.AuthorityTemplate;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import net.dv8tion.jda.api.Permission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The files of {@code channels/} read together, and {@code authority.yml} beside them.
 */
class ChannelFilesTest {
	private Configura configura;

	@BeforeEach
	void setUp() {
		configura = ConfiguraConfiguration.build(ConfigurationType.YAML,
				() -> MappedAtlas.empty().with("yui-confirmations", DiscordKind.CHANNEL, 9L));
	}

	@Test
	void files_AreMergedWithCategoriesByTheirOrder() throws IOException {
		ChannelFiles files = new ChannelFiles();
		files.add("software.yml", read("""
				categories:
				  socialismus:
				    order: 30
				    id: socialismus
				    access:
				      - level: read
				        requires: [ { language: ru } ]
				    channels:
				      s-news:
				        type: announcement
				      s-help-ru:
				        access:
				          - level: write
				            requires: [ { language: ru } ]
				            allow: [MESSAGE_MANAGE]
				"""));
		files.add("staff.yml", read("""
				categories:
				  staff:
				    order: 10
				    channels:
				      yui-confirmations: {}
				channels:
				  rules:
				    id: "1208892091506237502"
				    access: []
				"""));

		Channels merged = files.merged();

		assertEquals(List.of("staff", "socialismus"), List.copyOf(merged.getCategories().keySet()));
		DeclaredCategory socialismus = merged.getCategories().get("socialismus");
		assertEquals("socialismus", socialismus.getId());
		assertEquals(DeclaredChannelType.ANNOUNCEMENT, socialismus.getChannels().get("s-news").getType());
		assertNull(socialismus.getChannels().get("s-news").getAccess());
		AccessEntry write = socialismus.getChannels().get("s-help-ru").getAccess().getFirst();
		assertEquals(AccessLevel.WRITE, write.getLevel());
		assertEquals(Set.of(Permission.MESSAGE_MANAGE), write.getAllow());
		assertEquals("1208892091506237502", merged.getChannels().get("rules").getId());
		assertEquals(List.of(), merged.getChannels().get("rules").getAccess());
	}

	@Test
	void aChannelInTwoFiles_StopsYuiNamingBoth() throws IOException {
		ChannelFiles files = new ChannelFiles();
		files.add("a.yml", read("categories:\n  first:\n    channels:\n      help: {}\n"));

		IllegalStateException failure = assertThrows(IllegalStateException.class,
				() -> files.add("b.yml", read("channels:\n  help: {}\n")));
		assertTrue(failure.getMessage().contains("a.yml") && failure.getMessage().contains("b.yml"), failure.getMessage());
	}

	@Test
	void aKeyThatIsNoKey_StopsYui() throws IOException {
		ChannelFiles files = new ChannelFiles();

		assertThrows(IllegalStateException.class, () -> files.add("a.yml", read("categories:\n  Socialismus: {}\n")));
	}

	@Test
	void authority_TakesItsDefaultsAndNamesItsChannel() throws IOException {
		AuthoritySettings defaults = new AuthorityTemplate(configura).supply(new AuthoritySettings());
		AuthoritySettings settings = configura.mapper().readerForUpdating(defaults).readValue("""
				confirmations: yui-confirmations
				mass-take: 3
				""");

		assertEquals("yui-confirmations", settings.getConfirmations().getText());
		assertEquals(3, settings.getMassTake());
		assertEquals(3600, settings.getCheckEvery().getSeconds());
		assertEquals(1, settings.getConfirmers().getConditions().items().size());
	}

	private Channels read(String yaml) throws IOException {
		return configura.mapper().readValue(yaml, Channels.class);
	}
}
