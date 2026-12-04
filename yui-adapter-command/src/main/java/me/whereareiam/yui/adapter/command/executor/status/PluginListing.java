package me.whereareiam.yui.adapter.command.executor.status;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.chassis.type.ExtensionState;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.StatusMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.PluginManager;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * The plugins {@code /status} lists, as a field: a line each, sorted by id, with a mark of its state (🟢 enabled,
 * ⚪ disabled, 🟡 waiting, 🔴 failed), its id and its version. {@code /plugin} shows the rest of a plugin.
 */
@Component
@RequiredArgsConstructor
public class PluginListing {
	private static final StatusMessages.Plugins MESSAGES = new GeneratedCommandMessages().status().overview().plugins();

	private final @NotNull PluginManager pluginManager;
	private final @NotNull TextService texts;

	/**
	 * Adds the plugins' field to the embed.
	 *
	 * @param embed      the embed of {@code /status}
	 * @param fluctlight the member the status is shown to, whose language the texts are in
	 */
	public void addTo(@NotNull EmbedBuilder embed, @NotNull Fluctlight fluctlight) {
		List<String> lines = pluginManager.plugins().stream()
				.sorted(Comparator.comparing(InstalledExtension::getId))
				.map(plugin -> texts.resolve(MESSAGES.line(mark(plugin.getState()), plugin.getId(), version(plugin)), fluctlight))
				.toList();
		String value = lines.isEmpty() ? texts.resolve(MESSAGES.empty(), fluctlight) : fitted(lines);

		embed.addField(texts.resolve(MESSAGES.title(), fluctlight), value, false);
	}

	private static String mark(ExtensionState state) {
		return switch (state) {
			case ENABLED -> "🟢";
			case DISABLED -> "⚪";
			case WAITING -> "🟡";
			case FAILED -> "🔴";
		};
	}

	private static String version(InstalledExtension plugin) {
		ExtensionDescriptor descriptor = plugin.getDescriptor();

		return descriptor == null ? "?" : descriptor.getVersion().toString();
	}

	// As many lines as a field holds, and an ellipsis for the rest.
	private static String fitted(List<String> lines) {
		StringBuilder value = new StringBuilder();
		for (String line : lines) {
			if (value.length() + line.length() + 3 > MessageEmbed.VALUE_MAX_LENGTH) return value.append("…").toString();

			value.append(line).append('\n');
		}

		return value.toString().trim();
	}
}
