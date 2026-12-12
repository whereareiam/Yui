package me.whereareiam.yui.api.component;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.PluginInteractionService;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A plugin's {@link LanguagePicker}: the path of its buttons is qualified with the plugin's id, as the plugin's
 * {@link PluginInteractionService} qualifies it, so the plugin's own listener hears them.
 */
@RequiredArgsConstructor
public class PluginLanguagePicker implements LanguagePicker {
	private final @NotNull String pluginId;
	private final @NotNull LanguagePicker delegate;

	@Override
	public @NotNull List<DiscordLocale> offered(@NotNull Predicate<DiscordLocale> filter) {
		return delegate.offered(filter);
	}

	@Override
	public @NotNull List<Button> buttons(
			@NotNull String path,
			@NotNull List<DiscordLocale> languages,
			@NotNull Fluctlight reader,
			@NotNull ComponentAttributes attributes
	) {
		return delegate.buttons(PluginInteractionService.qualify(pluginId, path), languages, reader, attributes);
	}

	@Override
	public @NotNull Optional<DiscordLocale> picked(@NotNull GenericComponentInteractionCreateEvent event) {
		return delegate.picked(event);
	}
}
