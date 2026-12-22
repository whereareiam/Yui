package me.whereareiam.yui.common.message.embed;

import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.syntax.Syntax;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.message.DeclaredTexts;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.model.config.style.Palette;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.api.model.config.style.embed.Embed;
import me.whereareiam.yui.api.model.config.style.embed.EmbedStyle;
import me.whereareiam.yui.common.config.template.SettingsTemplate;
import me.whereareiam.yui.common.config.template.style.EmbedsTemplate;
import me.whereareiam.yui.common.config.template.style.PaletteTemplate;
import me.whereareiam.yui.common.message.MessageConfiguration;
import me.whereareiam.yui.common.message.SemanticaTextService;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.awt.Color;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ConfiguredEmbedsTest {
	private static final Map<String, Value> STAR = Map.of(
			"sender", Value.text("asuna"),
			"sender.url", Value.text("https://github.com/asuna"),
			"project", Value.text("whereareiam/Yui"),
			"project.url", Value.text("https://github.com/whereareiam/Yui")
	);

	@TempDir
	Path folder;

	private final StaticListableBeanFactory beans = new StaticListableBeanFactory();
	private EmbedStyle style = new EmbedsTemplate().supply(new EmbedStyle());
	private final Palette palette = new PaletteTemplate().supply(new Palette());
	private Semantica semantica;
	private TextService texts;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		Syntax syntax = new MessageConfiguration().syntax();
		List<DeclaredTexts> declared = List.of(new DeclaredTexts(TextService.class), new DeclaredTexts(MessageConfiguration.class));
		semantica = new MessageConfiguration().semantica(declared, syntax, ConfigPath.of(folder));

		ObjectProvider<Settings> settings = mock(ObjectProvider.class);
		when(settings.getObject()).thenReturn(new SettingsTemplate().supply(new Settings()));
		texts = new SemanticaTextService(semantica, syntax, mock(ObjectProvider.class), settings);
		beans.addBean("palette", palette);
	}

	@AfterEach
	void tearDown() {
		semantica.close();
	}

	@Test
	void yuisKinds_TakeTheirPaletteColour_AndTheirTexts() {
		MessageEmbed primary = embeds().primary().build();

		assertEquals(palette.resolve(StyleColor.named("brand")), primary.getColor());
		assertEquals("Yui", Objects.requireNonNull(primary.getFooter()).getText());
		assertNull(primary.getAuthor());
		assertEquals(palette.resolve(StyleColor.named("red")), embeds().error().setTitle("Failed").build().getColor());
	}

	@Test
	void anEmbed_FillsInItsValues_WithAuthorAndFooterPlain_AndLeavesOutWhatComesOutEmpty() {
		put("star", embed("{sender}", "[{project}] New star added", "{project.url}", "{labels}"));

		MessageEmbed star = embeds().of("star", Map.of("sender", Value.text("renovate[bot]"), "project", Value.text("whereareiam/Yui"),
				"project.url", Value.text("https://github.com/whereareiam/Yui"), "labels", Value.text(""))).build();

		assertEquals("renovate[bot]", Objects.requireNonNull(star.getAuthor()).getName());
		assertEquals("[whereareiam/Yui] New star added", star.getTitle());
		assertEquals("https://github.com/whereareiam/Yui", star.getUrl());
		assertNull(star.getFooter());
	}

	@Test
	void anEmbed_TakesWhatItLeavesUnset_FromTheOneItExtends() {
		put("issue", embed("{sender}", "Issue opened", null, "{project}"));
		Embed closed = Embed.of("issue");
		closed.setColor(StyleColor.hex("#000000"));
		closed.setTitle("Issue closed");
		put("issue-closed", closed);

		MessageEmbed post = embeds().of("issue-closed", STAR).build();

		assertEquals("Issue closed", post.getTitle());
		assertEquals("asuna", Objects.requireNonNull(post.getAuthor()).getName());
		assertEquals("whereareiam/Yui", Objects.requireNonNull(post.getFooter()).getText());
		assertEquals(new Color(0x000000), post.getColor());
	}

	@Test
	void aPluginsEmbed_IsNamedWithItsId_AndTheFileChangesOnlyWhatItWrites() {
		ConfiguredEmbeds embeds = embeds();
		embeds.add("feeds", Map.of("star", embed("{sender}", "[{project}] New star added", "{project.url}", null)));
		put("feeds:star", color(StyleColor.hex("#FFD33D")));

		MessageEmbed star = embeds.of("feeds:star", STAR).build();

		assertEquals("[whereareiam/Yui] New star added", star.getTitle());
		assertEquals(new Color(0xFFD33D), star.getColor());

		embeds.remove("feeds");
		put("feeds:star", null);
		assertThrows(IllegalArgumentException.class, () -> embeds.of("feeds:star", STAR));
	}

	@Test
	void anEmbedThatExtendsAPluginsEmbed_WaitsForThePlugin_ThenIsChecked() {
		put("mine", Embed.of("feeds:star"));
		ConfiguredEmbeds embeds = embeds();

		embeds.add("feeds", Map.of("star", embed(null, "[{project}] New star added", null, null)));

		assertEquals("[whereareiam/Yui] New star added", embeds.of("mine", STAR).build().getTitle());
	}

	@Test
	void faults_NameWhatIsWrong() {
		ConfiguredEmbeds embeds = embeds();
		Embed unknown = Embed.of("nothing");
		Embed violet = color(StyleColor.named("violet"));
		Embed labels = embed(null, "{title} {labels}", null, null);

		assertEquals(List.of("it extends nothing, which is no embed"), embeds.faults(unknown, name -> true));
		assertEquals(List.of("color names no colour 'violet' in style/palette.yml"), embeds.faults(violet, name -> true));
		assertEquals(List.of("title: {labels} is a value nothing gives"), embeds.faults(labels, Set.of("title")::contains));
	}

	@Test
	void embedsThatExtendEachOtherInACircle_AreRefused() {
		put("a", Embed.of("b"));
		put("b", Embed.of("a"));

		IllegalStateException refused = assertThrows(IllegalStateException.class, this::embeds);

		assertTrue(refused.getMessage().contains("go round in a circle"), refused.getMessage());
	}

	@Test
	void anEmbedWhoseColourIsNotInThePalette_IsRefused() {
		put("info", color(StyleColor.named("violet")));

		IllegalStateException refused = assertThrows(IllegalStateException.class, this::embeds);

		assertEquals("style/embeds.yml: info: color names no colour 'violet' in style/palette.yml", refused.getMessage());
	}

	@Test
	void aReload_ReadsTheStyleAsItStandsThen() {
		ConfiguredEmbeds embeds = embeds();

		put("info", color(StyleColor.hex("#8A5CF6")));
		embeds.reload();

		assertEquals(new Color(0x8A5CF6), embeds.info().setTitle("Note").build().getColor());
	}

	private void put(String name, Embed embed) {
		Map<String, Embed> embeds = new LinkedHashMap<>(style.all());
		if (embed == null) embeds.remove(name);
		else embeds.put(name, embed);

		style = new EmbedStyle(embeds);
	}

	private static Embed color(StyleColor color) {
		Embed embed = new Embed();
		embed.setColor(color);

		return embed;
	}

	private static Embed embed(String author, String title, String link, String footer) {
		Embed embed = new Embed();
		if (author != null) {
			Embed.Author line = new Embed.Author();
			line.setName(author);
			embed.setAuthor(line);
		}
		embed.setTitle(title);
		embed.setLink(link);
		if (footer != null) {
			Embed.Footer line = new Embed.Footer();
			line.setText(footer);
			embed.setFooter(line);
		}

		return embed;
	}

	@SuppressWarnings("unchecked")
	private ConfiguredEmbeds embeds() {
		ObjectProvider<Palette> palettes = beans.getBeanProvider(Palette.class);
		ObjectProvider<EmbedStyle> styles = mock(ObjectProvider.class);
		when(styles.getObject()).thenAnswer(invocation -> style);
		EmbedCatalog catalog = new EmbedCatalog(styles);

		return new ConfiguredEmbeds(catalog, new EmbedFilling(texts, palettes), texts, palettes);
	}
}
