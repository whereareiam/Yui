package me.whereareiam.yui.adapter.command.executor.status;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.StatusMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.installation.api.SettingOrigins;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Where the settings of one configuration file come from, as {@code /status <file>} shows it: a line each with the
 * file that names it, never its value, which may be a secret.
 */
@Component
@RequiredArgsConstructor
public class OriginsListing {
	private static final StatusMessages.Origins MESSAGES = new GeneratedCommandMessages().status().origins();

	private final @NotNull SettingOrigins origins;
	private final @NotNull TextService texts;

	/**
	 * @param embed      the embed that shows them
	 * @param file       the file's path in the configuration folder, without extension
	 * @param fluctlight the member it is shown to, whose language the texts are in
	 */
	public void addTo(@NotNull EmbedBuilder embed, @NotNull String file, @NotNull Fluctlight fluctlight) {
		embed.setTitle(texts.resolve(MESSAGES.title(file), fluctlight));
		embed.setDescription(description(file, fluctlight));
	}

	private String description(String file, Fluctlight fluctlight) {
		Map<String, String> settings;
		try {
			settings = origins.of(file);
		} catch (IllegalArgumentException problem) {
			return texts.resolve(MESSAGES.invalid(), fluctlight);
		}

		return settings.isEmpty() ? texts.resolve(MESSAGES.empty(), fluctlight) : lines(settings, fluctlight);
	}

	// As many lines as a description holds, and an ellipsis for the rest.
	private String lines(Map<String, String> settings, Fluctlight fluctlight) {
		StringBuilder lines = new StringBuilder();
		for (Map.Entry<String, String> setting : settings.entrySet()) {
			String line = texts.resolve(MESSAGES.line(setting.getKey(), setting.getValue()), fluctlight);
			if (lines.length() + line.length() + 3 > MessageEmbed.DESCRIPTION_MAX_LENGTH) return lines.append("…").toString();

			lines.append(line).append('\n');
		}

		return lines.toString().trim();
	}
}
