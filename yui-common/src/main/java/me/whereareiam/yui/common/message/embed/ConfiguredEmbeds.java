package me.whereareiam.yui.common.message.embed;

import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Value;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.ChosenEmbed;
import me.whereareiam.yui.api.message.embed.EmbedChoices;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.api.style.model.config.Palette;
import me.whereareiam.yui.api.style.model.config.StyleColor;
import net.dv8tion.jda.api.EmbedBuilder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * The embeds of {@code style/embeds.yml} and of the running plugins ({@link EmbedCatalog}), read as they stand at each
 * call. An embed with a fault is refused when Yui starts, on every reload and when the plugin that ships it starts, so
 * Yui never runs with it; one that extends an embed of a plugin that is not running waits for that plugin. The embeds
 * a plugin's files choose for its messages ({@link EmbedChoices}) are checked with them.
 */
@Component
public class ConfiguredEmbeds implements Embeds, Reloadable {
	// Yui's own embeds and those of the file insert no values: the code that fills them gives none it could check.
	private static final Predicate<String> ANY = name -> true;

	private final @NotNull EmbedCatalog catalog;
	private final @NotNull EmbedFilling filling;
	private final @NotNull TextService texts;
	private final @NotNull ObjectProvider<Palette> palette;
	// What each running plugin's files choose, by its id.
	private final Map<String, List<EmbedChoices>> choices = new ConcurrentHashMap<>();

	public ConfiguredEmbeds(
			@NotNull EmbedCatalog catalog,
			@NotNull EmbedFilling filling,
			@NotNull TextService texts,
			@NotNull ObjectProvider<Palette> palette
	) {
		this.catalog = catalog;
		this.filling = filling;
		this.texts = texts;
		this.palette = palette;
		reload();
	}

	/**
	 * @throws IllegalStateException when an embed has a fault, naming each with its file
	 */
	@Override
	public void reload() {
		List<String> faults = new ArrayList<>();
		for (String name : catalog.names()) {
			if (waiting(name)) continue;

			faults(Embed.of(name), ANY).forEach(fault -> faults.add("style/embeds.yml: " + name + ": " + fault));
		}
		choices.forEach((plugin, chosen) -> chosen.stream()
				.flatMap(each -> each.choices().stream())
				.filter(choice -> !waiting(choice.getEmbed().getBase()))
				.forEach(choice -> faults(choice.getEmbed(), choice.getValues()::contains)
						.forEach(fault -> faults.add("plugins/" + plugin + "/" + choice.getSetting() + ": " + fault))));

		if (!faults.isEmpty()) throw new IllegalStateException(String.join("; ", faults));
	}

	/**
	 * @param plugin a starting plugin's id
	 * @param own    its embeds by bare name
	 * @param chosen the embeds its files choose for its messages
	 * @throws IllegalStateException when one of them, or an embed that waited for them, has a fault; they are not added
	 *                               then
	 */
	public void add(@NotNull String plugin, @NotNull Map<String, Embed> own, @NotNull List<EmbedChoices> chosen) {
		catalog.add(plugin, own);
		choices.put(plugin, List.copyOf(chosen));
		try {
			reload();
		} catch (IllegalStateException fault) {
			remove(plugin);
			throw fault;
		}
	}

	/**
	 * @param plugin a stopping plugin's id
	 */
	public void remove(@NotNull String plugin) {
		catalog.remove(plugin);
		choices.remove(plugin);
	}

	@Override
	public @NotNull EmbedBuilder primary() {
		return of("primary", Map.of());
	}

	@Override
	public @NotNull EmbedBuilder secondary() {
		return of("secondary", Map.of());
	}

	@Override
	public @NotNull EmbedBuilder success() {
		return of("success", Map.of());
	}

	@Override
	public @NotNull EmbedBuilder warning() {
		return of("warning", Map.of());
	}

	@Override
	public @NotNull EmbedBuilder error() {
		return of("error", Map.of());
	}

	@Override
	public @NotNull EmbedBuilder info() {
		return of("info", Map.of());
	}

	@Override
	public boolean has(@NotNull String name) {
		return catalog.named(name).isPresent();
	}

	@Override
	public @NotNull EmbedBuilder of(@NotNull String name, @NotNull Map<String, ? extends Value> values) {
		if (!has(name)) throw new IllegalArgumentException("No embed is named " + name);

		return filling.fill(catalog.complete(Embed.of(name)), values);
	}

	@Override
	public @NotNull EmbedBuilder of(@NotNull Embed embed, @NotNull Map<String, ? extends Value> values) {
		return filling.fill(sound(embed), values);
	}

	@Override
	public @NotNull EmbedBuilder of(@NotNull ChosenEmbed chosen) {
		return filling.fill(sound(chosen.getEmbed()), catalog.written(chosen.getEmbed()), chosen);
	}

	@Override
	public @NotNull List<String> faults(@NotNull Embed embed, @NotNull Predicate<String> known) {
		Embed complete;
		try {
			complete = catalog.complete(embed);
		} catch (IllegalArgumentException broken) {
			return List.of(broken.getMessage());
		}

		List<String> faults = new ArrayList<>();
		color(complete.getColor(), faults);
		author(faults, complete.getAuthor(), known);

		check(faults, "title", complete.getTitle(), known);
		check(faults, "link", complete.getLink(), known);
		check(faults, "description", complete.getDescription(), known);
		fields(faults, complete, known);

		check(faults, "thumbnail", complete.getThumbnail(), known);
		check(faults, "image", complete.getImage(), known);
		footer(faults, complete.getFooter(), known);

		return faults;
	}

	private Embed sound(Embed embed) {
		List<String> faults = faults(embed, ANY);
		if (!faults.isEmpty()) throw new IllegalArgumentException(String.join("; ", faults));

		return catalog.complete(embed);
	}

	// Whether the embed is, or extends at some step, an embed of a plugin that is not running, whose start checks it.
	private boolean waiting(@Nullable String name) {
		String base = name;
		for (int step = 0; base != null && step <= catalog.names().size(); step++) {
			if (!catalog.present(base)) return true;

			base = catalog.named(base).map(Embed::getBase).orElse(null);
		}

		return false;
	}

	private void color(@Nullable StyleColor color, List<String> faults) {
		if (!(color instanceof StyleColor.Named named) || palette.getObject().get(named.name()).isPresent()) return;

		faults.add("color names no colour '" + named.name() + "' in style/palette.yml");
	}

	private void author(List<String> faults, Embed.@Nullable Author author, Predicate<String> known) {
		if (author == null) return;

		check(faults, "author.name", author.getName(), known);
		check(faults, "author.url", author.getUrl(), known);
		check(faults, "author.icon", author.getIcon(), known);
	}

	private void footer(List<String> faults, Embed.@Nullable Footer footer, Predicate<String> known) {
		if (footer == null) return;

		check(faults, "footer.text", footer.getText(), known);
		check(faults, "footer.icon", footer.getIcon(), known);
	}

	private void fields(List<String> faults, Embed embed, Predicate<String> known) {
		if (embed.getFields() == null) return;

		for (int index = 0; index < embed.getFields().size(); index++) {
			Embed.Field field = embed.getFields().get(index);
			check(faults, "fields[" + index + "].name", field.getName(), known);
			check(faults, "fields[" + index + "].value", field.getValue(), known);
		}
	}

	private void check(List<String> faults, String slot, @Nullable String written, Predicate<String> known) {
		if (written == null) return;

		texts.faults(Content.of(written), known).forEach(fault -> faults.add(slot + ": " + fault));
	}
}
