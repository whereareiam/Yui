package me.whereareiam.yui.adapter.command.executor.plugin.view;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.chassis.type.ExtensionState;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.adapter.command.executor.plugin.Category;
import me.whereareiam.yui.adapter.command.executor.plugin.PluginListeners;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.PluginMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.PluginManager;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;

/**
 * The first screen of {@code /plugin}: the plugins by state, the active, the disabled and the waiting or failed, and
 * the controls that open a {@link Category}'s view or reload every plugin.
 */
@Component
@RequiredArgsConstructor
public class PluginOverview {
	private static final PluginMessages MESSAGES = new GeneratedCommandMessages().plugin();
	private static final int SHOWN_LINES = 5;

	private final @NotNull PluginManager pluginManager;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull InteractionService interactions;
	private final @NotNull PluginLines lines;

	/**
	 * @param fluctlight the member it is shown to, whose language the texts are in
	 * @return the overview of the plugins
	 */
	public @NotNull EmbedBuilder embed(@NotNull Fluctlight fluctlight) {
		EmbedBuilder embed = embeds.primary();
		embed.setTitle(texts.resolve(MESSAGES.main().title(), fluctlight));
		embed.setDescription(texts.resolve(MESSAGES.main().description(), fluctlight));

		List<InstalledExtension> all = pluginManager.plugins().stream()
				.sorted(Comparator.comparing(InstalledExtension::getId))
				.toList();
		PluginMessages.Main.Fields fields = MESSAGES.main().fields();
		field(embed, fluctlight, fields::enabled, inState(all, ExtensionState.ENABLED));
		field(embed, fluctlight, fields::disabled, inState(all, ExtensionState.DISABLED));
		field(embed, fluctlight, fields::waiting, all.stream()
				.filter(plugin -> plugin.getState() == ExtensionState.WAITING || plugin.getState() == ExtensionState.FAILED)
				.toList());

		return embed;
	}

	/**
	 * @param fluctlight the member they are shown to
	 * @return the row of controls below the overview
	 */
	public @NotNull ActionRow controls(@NotNull Fluctlight fluctlight) {
		PluginMessages.Controls controls = MESSAGES.controls();

		return ActionRow.of(
				view(Category.ENABLE, controls.enable(), fluctlight),
				view(Category.DISABLE, controls.disable(), fluctlight),
				view(Category.RELOAD, controls.reload(), fluctlight),
				view(Category.RESCAN, controls.rescan(), fluctlight),
				interactions.createButton(ButtonStyle.PRIMARY, PluginListeners.RELOAD_ALL, texts.resolve(controls.reloadAll(), fluctlight))
		);
	}

	private Button view(Category category, Message label, Fluctlight fluctlight) {
		String text = texts.resolve(label, fluctlight);

		return interactions.createButton(ButtonStyle.SECONDARY, PluginListeners.CATEGORY, text, category.getAction()).getButton();
	}

	private void field(EmbedBuilder embed, Fluctlight fluctlight, IntFunction<Message> heading, List<InstalledExtension> plugins) {
		if (plugins.isEmpty()) return;

		List<String> lines = this.lines.of(plugins, fluctlight);

		embed.addField(texts.resolve(heading.apply(plugins.size()), fluctlight), shorten(String.join("\n", lines)), true);
	}

	private static List<InstalledExtension> inState(List<InstalledExtension> plugins, ExtensionState state) {
		return plugins.stream().filter(plugin -> plugin.getState() == state).toList();
	}

	private static String shorten(String listing) {
		String[] lines = listing.split("\n");
		if (lines.length <= SHOWN_LINES) return listing;

		return String.join("\n", Arrays.copyOf(lines, SHOWN_LINES)) + "\n...";
	}
}
