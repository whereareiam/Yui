package me.whereareiam.yui.api.component;

import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Buttons that let a member pick a language, the same wherever a language is picked: a button per language, showing
 * the emoji {@code languages.yml} gives it, or its name in the reader's language as
 * {@link me.whereareiam.yui.api.language.LanguageNames} gives it when it has no emoji Discord takes. A plugin's
 * picker qualifies the path with the plugin's id, as its {@code InteractionService} does.
 *
 * <pre>{@code
 * List<Button> buttons = picker.buttons("language", picker.offered(language -> !member.speaks(language)), member, attributes);
 *
 * @ComponentListener("language")
 * public void onLanguage(@NotNull Fluctlight member, @NotNull ButtonInteractionEvent event) {
 *     picker.picked(event).ifPresent(language -> fluctlights.addAdditionalLanguage(member, language));
 * }
 * }</pre>
 */
public interface LanguagePicker {
	/**
	 * @param filter which of the languages the server offers to keep
	 * @return the languages {@code languages.yml} offers that pass the filter, in its order
	 */
	@NotNull List<DiscordLocale> offered(@NotNull Predicate<DiscordLocale> filter);

	/**
	 * Makes a button for each language, carrying the language to the listener of the path.
	 *
	 * @param path       the listener path of the buttons
	 * @param languages  the languages, in the order of the buttons
	 * @param reader     whose language the names are in
	 * @param attributes what every button carries besides its language, such as who alone may use it
	 * @return the buttons, to lay out with {@link ButtonGrid}
	 */
	@NotNull List<Button> buttons(
			@NotNull String path,
			@NotNull List<DiscordLocale> languages,
			@NotNull Fluctlight reader,
			@NotNull ComponentAttributes attributes
	);

	/**
	 * @param event a click on one of the picker's buttons
	 * @return the language it carries, or empty when it carries none, as after a restart
	 */
	@NotNull Optional<DiscordLocale> picked(@NotNull GenericComponentInteractionCreateEvent event);
}
