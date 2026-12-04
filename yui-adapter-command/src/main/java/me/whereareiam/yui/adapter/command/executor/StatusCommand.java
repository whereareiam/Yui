package me.whereareiam.yui.adapter.command.executor;

import com.sun.management.OperatingSystemMXBean;
import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.StatusMessages;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.model.fluctlight.Fluctlight;
import me.whereareiam.yui.api.persistence.LanguagePersistence;
import me.whereareiam.yui.api.plugin.PluginManager;
import me.whereareiam.yui.api.util.style.StyleKit;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.util.*;

@Component
@RequiredArgsConstructor
public class StatusCommand {
	private static final StatusMessages MESSAGES = new GeneratedCommandMessages().status();

	private final PluginManager pluginManager;
	private final LanguagePersistence languagePersistence;
	private final ObjectProvider<Settings> settingsProvider;
	private final TextService texts;

	@Definition("status")
	@Command("status")
	public void onCommand(Interaction interaction) {
		Fluctlight fluctlight = interaction.fluctlight();

		EmbedBuilder embed = StyleKit.embeds().info();
		embed.setTitle(texts.resolve(MESSAGES.overview().title(), fluctlight));
		embed.setDescription(buildDescription(fluctlight));

		addMemoryField(embed, fluctlight);
		addCpuField(embed, fluctlight);
		addJavaField(embed, fluctlight);
		addOsField(embed, fluctlight);
		addLocaleField(embed, fluctlight);

		interaction.replyCallback()
				.replyEmbeds(embed.build())
				.setEphemeral(true)
				.queue();
	}

	private void addMemoryField(EmbedBuilder embed, Fluctlight fluctlight) {
		Runtime runtime = Runtime.getRuntime();
		long usedBytes = runtime.totalMemory() - runtime.freeMemory();
		long allocatedBytes = runtime.totalMemory();
		long maxBytes = runtime.maxMemory();
		int percent = allocatedBytes > 0 ? (int) Math.round((usedBytes * 100.0) / allocatedBytes) : 0;

		String title = texts.resolve(MESSAGES.overview().fields().memory().title(), fluctlight);
		Message memory = MESSAGES.overview().fields().memory()
				.value(formatBytes(usedBytes), formatBytes(allocatedBytes), percent, formatBytes(maxBytes));
		String value = texts.resolve(memory, fluctlight);

		embed.addField(title, value, true);
	}

	private void addCpuField(EmbedBuilder embed, Fluctlight fluctlight) {
		String processLoad = resolveProcessLoad();

		int cores = Runtime.getRuntime().availableProcessors();

		String title = texts.resolve(MESSAGES.overview().fields().cpu().title(), fluctlight);
		String value = texts.resolve(MESSAGES.overview().fields().cpu().value(processLoad, cores), fluctlight);

		embed.addField(title, value, true);
	}

	private void addJavaField(EmbedBuilder embed, Fluctlight fluctlight) {
		String runtimeName = System.getProperty("java.runtime.name");
		String runtimeVersion = System.getProperty("java.runtime.version");
		String runtime = joinNonBlank(runtimeName, runtimeVersion, System.getProperty("java.version"));
		String vendor = System.getProperty("java.vendor");
		String vm = System.getProperty("java.vm.name");

		String title = texts.resolve(MESSAGES.overview().fields().java().title(), fluctlight);
		Message java = MESSAGES.overview().fields().java().value(nullToFallback(runtime), nullToFallback(vendor), nullToFallback(vm));
		String value = texts.resolve(java, fluctlight);

		embed.addField(title, value, false);
	}

	private void addOsField(EmbedBuilder embed, Fluctlight fluctlight) {
		String name = System.getProperty("os.name");
		String version = System.getProperty("os.version");
		String arch = System.getProperty("os.arch");

		String title = texts.resolve(MESSAGES.overview().fields().os().title(), fluctlight);
		String osValue = joinNonBlank(name, version, arch);
		String value = texts.resolve(MESSAGES.overview().fields().os().value(nullToFallback(osValue)), fluctlight);

		embed.addField(title, value, false);
	}

	private void addLocaleField(EmbedBuilder embed, Fluctlight fluctlight) {
		DiscordLocale defaultLocale = settingsProvider.getObject().getLocale();
		Collection<DiscordLocale> availableLocales = languagePersistence.getAvailableLanguages();
		List<DiscordLocale> available = availableLocales == null ? new ArrayList<>() : new ArrayList<>(availableLocales);
		available.removeIf(Objects::isNull);
		available.sort(Comparator.comparing(DiscordLocale::getLocale));

		String title = texts.resolve(MESSAGES.overview().fields().locale().title(), fluctlight);
		String defaultValue = defaultLocale != null ? defaultLocale.getLocale() : "N/A";
		String availableValue = available.isEmpty()
				? "N/A"
				: String.join(", ", available.stream().map(DiscordLocale::getLocale).toList());

		String value = texts.resolve(MESSAGES.overview().fields().locale().value(defaultValue, availableValue), fluctlight);

		embed.addField(title, value, false);
	}

	private String buildDescription(Fluctlight fluctlight) {
		String template = texts.resolve(MESSAGES.overview().description(), fluctlight);
		String plugins = buildPluginsBlock(fluctlight);
		if (template == null || template.isBlank()) return plugins;
		if (template.contains("<plugins>")) return template.replace("<plugins>", plugins).trim();
		return (template + "\n" + plugins).trim();
	}

	private String buildPluginsBlock(Fluctlight fluctlight) {
		String title = texts.resolve(MESSAGES.overview().plugins().title(), fluctlight);
		String format = texts.resolve(MESSAGES.overview().plugins().format(), fluctlight);

		List<String> lines = new ArrayList<>();
		pluginManager.plugins().stream()
				.sorted(Comparator.comparing(plugin -> safeLowerName(name(plugin), plugin.getId())))
				.forEach(plugin -> addPluginLine(lines, formatPluginLine(
						format,
						name(plugin),
						plugin.getDescriptor() == null ? null : plugin.getDescriptor().getVersion().toString(),
						plugin.getDescriptor() == null ? List.of() : plugin.getDescriptor().getAuthors(),
						plugin.getId(),
						plugin.getJar().getFileName().toString(),
						status(plugin, fluctlight)
				)));

		if (lines.isEmpty()) {
			lines.add(texts.resolve(MESSAGES.overview().plugins().empty(), fluctlight));
		}

		return title + "\n" + String.join("\n", lines);
	}

	private static String name(InstalledExtension plugin) {
		return plugin.getDescriptor() == null ? plugin.getId() : plugin.getDescriptor().getName();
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

	private String formatPluginLine(
			String format,
			String name,
			String version,
			List<String> authors,
			String id,
			String jarBase,
			String statusLabel
	) {
		String displayName = resolvePluginName(name, id, jarBase);

		String versionToken = (version == null || version.isBlank()) ? "" : version;

		String authorsText = "";
		if (authors != null && !authors.isEmpty()) {
			String joined = String.join(", ", authors);
			if (!joined.isBlank()) authorsText = joined;
		}

		String idToken = (id == null || id.isBlank()) ? "" : id;
		String jarToken = (jarBase == null || jarBase.isBlank()) ? "" : jarBase;
		String statusToken = statusLabel == null ? "" : statusLabel;

		Map<String, String> tokens = new HashMap<>();
		tokens.put("name", displayName);
		tokens.put("version", versionToken);
		tokens.put("authors", authorsText);
		tokens.put("id", idToken);
		tokens.put("jar", jarToken);
		tokens.put("status", statusToken);

		String rendered = format;
		if (rendered == null || rendered.isBlank()) return "";

		rendered = replaceTokens(rendered, tokens);

		return normalizeSpaces(rendered);
	}

	private void addPluginLine(List<String> lines, String line) {
		if (line == null || line.isBlank()) return;
		lines.add(line);
	}

	private String normalizeSpaces(String value) {
		if (value == null) return "";
		return value.replaceAll("\\s{2,}", " ").trim();
	}

	private String replaceTokens(String format, Map<String, String> tokens) {
		String result = format;
		for (Map.Entry<String, String> entry : tokens.entrySet()) {
			String token = "<" + entry.getKey() + ">";
			String value = entry.getValue() == null ? "" : entry.getValue();
			result = result.replace(token, value);
		}
		return result;
	}

	private OperatingSystemMXBean getOsBean() {
		java.lang.management.OperatingSystemMXBean base = ManagementFactory.getOperatingSystemMXBean();
		if (!(base instanceof OperatingSystemMXBean osBean)) return null;
		return osBean;
	}

	private String formatBytes(long bytes) {
		if (bytes < 0) return "N/A";

		final long kb = 1024;
		final long mb = kb * 1024;
		final long gb = mb * 1024;

		if (bytes >= gb) return String.format("%.2f GB", bytes / (double) gb);
		if (bytes >= mb) return String.format("%.2f MB", bytes / (double) mb);
		if (bytes >= kb) return String.format("%.2f KB", bytes / (double) kb);

		return bytes + " B";
	}


	private String joinNonBlank(String primary, String secondary, String fallback) {
		String value = joinNonBlank(primary, secondary);
		return (value == null || value.isBlank()) ? fallback : value;
	}

	private String joinNonBlank(String first, String second) {
		StringBuilder sb = new StringBuilder();
		if (first != null && !first.isBlank()) sb.append(first);
		if (second != null && !second.isBlank()) {
			if (!sb.isEmpty()) sb.append(" ");
			sb.append(second);
		}
		String result = sb.toString();
		if (result.isBlank()) return null;
		return result;
	}

	private String nullToFallback(String value) {
		return (value == null || value.isBlank()) ? "N/A" : value;
	}

	private String safeLowerName(String name, String fallback) {
		String value = (name == null || name.isBlank()) ? fallback : name;
		if (value == null) return "";
		return value.toLowerCase(Locale.ROOT);
	}

	private String resolvePluginName(String name, String id, String jarBase) {
		if (name != null && !name.isBlank()) return name;
		if (jarBase != null && !jarBase.isBlank()) return jarBase;
		if (id != null && !id.isBlank()) return id;
		return "Unknown";
	}

	private String resolveProcessLoad() {
		OperatingSystemMXBean osBean = getOsBean();
		if (osBean == null) return "N/A";
		double load = osBean.getProcessCpuLoad();
		if (load < 0) return "N/A";
		return String.format(Locale.ROOT, "%.1f%%", load * 100.0);
	}
}
