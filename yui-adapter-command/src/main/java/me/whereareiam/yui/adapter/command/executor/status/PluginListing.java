package me.whereareiam.yui.adapter.command.executor.status;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.StatusMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The description of {@code /status}: its text with the installed plugins in place of {@code <plugins>}, a line each
 * in {@code commands.status.overview.plugins.format}, sorted by name. {@code StatusCommand} asks for it beside the
 * runtime's fields from {@link RuntimeFields}.
 */
@Component
@RequiredArgsConstructor
public class PluginListing {
	private static final StatusMessages MESSAGES = new GeneratedCommandMessages().status();

	private final @NotNull PluginManager pluginManager;
	private final @NotNull TextService texts;

	/**
	 * @param fluctlight the member the status is shown to, whose language the texts are in
	 * @return the description, the plugins' block where it names {@code <plugins>} or after it
	 */
	public @NotNull String description(@NotNull Fluctlight fluctlight) {
		String template = texts.resolve(MESSAGES.overview().description(), fluctlight);
		String plugins = pluginsBlock(fluctlight);
		if (template == null || template.isBlank()) return plugins;
		if (template.contains("<plugins>")) return template.replace("<plugins>", plugins).trim();

		return (template + "\n" + plugins).trim();
	}

	private String pluginsBlock(Fluctlight fluctlight) {
		String title = texts.resolve(MESSAGES.overview().plugins().title(), fluctlight);
		String format = texts.resolve(MESSAGES.overview().plugins().format(), fluctlight);

		List<String> lines = new ArrayList<>();
		pluginManager.plugins().stream()
				.sorted(Comparator.comparing(plugin -> safeLowerName(name(plugin), plugin.getId())))
				.forEach(plugin -> addPluginLine(lines, pluginLine(format, tokens(plugin, status(plugin, fluctlight)))));

		if (lines.isEmpty()) lines.add(texts.resolve(MESSAGES.overview().plugins().empty(), fluctlight));

		return title + "\n" + String.join("\n", lines);
	}

	private String status(InstalledExtension plugin, Fluctlight fluctlight) {
		StatusMessages.States states = MESSAGES.overview().plugins().status();
		Message state = switch (plugin.getState()) {
			case ENABLED -> states.enabled();
			case DISABLED -> states.disabled();
			case WAITING -> states.waiting();
			case FAILED -> states.failed();
		};

		return texts.resolve(state, fluctlight);
	}

	// What a plugin's line names: <name>, <version>, <authors>, <id>, <jar> and <status>.
	private static Map<String, String> tokens(InstalledExtension plugin, String statusLabel) {
		ExtensionDescriptor descriptor = plugin.getDescriptor();
		String version = descriptor == null ? null : descriptor.getVersion().toString();
		List<String> authors = descriptor == null ? List.of() : descriptor.getAuthors();
		String id = plugin.getId();
		String jarBase = plugin.getJar().getFileName().toString();

		Map<String, String> tokens = new HashMap<>();

		tokens.put("name", resolvePluginName(name(plugin), id, jarBase));
		tokens.put("version", (version == null || version.isBlank()) ? "" : version);
		tokens.put("authors", authorsText(authors));
		tokens.put("id", (id == null || id.isBlank()) ? "" : id);
		tokens.put("jar", (jarBase == null || jarBase.isBlank()) ? "" : jarBase);
		tokens.put("status", statusLabel == null ? "" : statusLabel);

		return tokens;
	}

	private static String authorsText(List<String> authors) {
		if (authors == null || authors.isEmpty()) return "";

		String joined = String.join(", ", authors);

		return joined.isBlank() ? "" : joined;
	}

	private static String pluginLine(String format, Map<String, String> tokens) {
		if (format == null || format.isBlank()) return "";

		return normalizeSpaces(replaceTokens(format, tokens));
	}

	private static void addPluginLine(List<String> lines, String line) {
		if (line == null || line.isBlank()) return;

		lines.add(line);
	}

	private static String normalizeSpaces(String value) {
		if (value == null) return "";

		return value.replaceAll("\\s{2,}", " ").trim();
	}

	private static String replaceTokens(String format, Map<String, String> tokens) {
		String result = format;
		for (Map.Entry<String, String> entry : tokens.entrySet()) {
			String token = "<" + entry.getKey() + ">";
			String value = entry.getValue() == null ? "" : entry.getValue();
			result = result.replace(token, value);
		}

		return result;
	}

	private static String name(InstalledExtension plugin) {
		return plugin.getDescriptor() == null ? plugin.getId() : plugin.getDescriptor().getName();
	}

	private static String safeLowerName(String name, String fallback) {
		String value = (name == null || name.isBlank()) ? fallback : name;
		if (value == null) return "";

		return value.toLowerCase(Locale.ROOT);
	}

	private static String resolvePluginName(String name, String id, String jarBase) {
		if (name != null && !name.isBlank()) return name;
		if (jarBase != null && !jarBase.isBlank()) return jarBase;
		if (id != null && !id.isBlank()) return id;

		return "Unknown";
	}
}
