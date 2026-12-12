package me.whereareiam.yui.api.component;

import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A language picker without Yui behind it: it offers the languages it was given, labels each button with its locale
 * and gives it the id {@code <path>#<locale>}, from which {@link #picked} reads the language back. Attributes are
 * not kept. For tests and plugin contexts that need a picker beneath them, not Discord.
 */
public final class PlainLanguagePicker implements LanguagePicker {
	private final List<DiscordLocale> offered;

	/**
	 * @param offered the languages the server offers, in order
	 */
	public PlainLanguagePicker(@NotNull List<DiscordLocale> offered) {
		this.offered = List.copyOf(offered);
	}

	@Override
	public @NotNull List<DiscordLocale> offered(@NotNull Predicate<DiscordLocale> filter) {
		return offered.stream().filter(filter).toList();
	}

	@Override
	public @NotNull List<Button> buttons(
			@NotNull String path,
			@NotNull List<DiscordLocale> languages,
			@NotNull Fluctlight reader,
			@NotNull ComponentAttributes attributes
	) {
		return languages.stream()
				.map(language -> Button.of(ButtonStyle.SECONDARY, path + "#" + language.getLocale(), language.getLocale()))
				.toList();
	}

	@Override
	public @NotNull Optional<DiscordLocale> picked(@NotNull GenericComponentInteractionCreateEvent event) {
		String id = event.getComponentId();
		if (id.indexOf('#') < 0) return Optional.empty();

		return Optional.of(DiscordLocale.from(id.substring(id.indexOf('#') + 1))).filter(language -> language != DiscordLocale.UNKNOWN);
	}
}
