package me.whereareiam.yui.adapter.command.executor.status;

import com.sun.management.OperatingSystemMXBean;
import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.StatusMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.persistence.core.fluctlight.LanguagePersistence;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * The fields of {@code /status} about the runtime Yui runs in: its memory, the processor, Java, the operating system
 * and the languages Yui speaks. {@code StatusCommand} adds them below the plugins {@link PluginListing} lists.
 */
@Component
@RequiredArgsConstructor
public class RuntimeFields {
	private static final StatusMessages.Fields MESSAGES = new GeneratedCommandMessages().status().overview().fields();
	private static final String UNKNOWN = "N/A";

	private final @NotNull LanguagePersistence languagePersistence;
	private final @NotNull ObjectProvider<Settings> settingsProvider;
	private final @NotNull TextService texts;

	/**
	 * Adds the runtime's fields to the status, in the order a reader looks for them.
	 *
	 * @param embed      the status
	 * @param fluctlight the member it is shown to, whose language the texts are in
	 */
	public void addTo(@NotNull EmbedBuilder embed, @NotNull Fluctlight fluctlight) {
		addMemoryField(embed, fluctlight);
		addCpuField(embed, fluctlight);
		addJavaField(embed, fluctlight);
		addOsField(embed, fluctlight);
		addLocaleField(embed, fluctlight);
	}

	private void addMemoryField(EmbedBuilder embed, Fluctlight fluctlight) {
		Runtime runtime = Runtime.getRuntime();
		long usedBytes = runtime.totalMemory() - runtime.freeMemory();
		long allocatedBytes = runtime.totalMemory();
		long maxBytes = runtime.maxMemory();
		int percent = allocatedBytes > 0 ? (int) Math.round((usedBytes * 100.0) / allocatedBytes) : 0;

		String title = texts.resolve(MESSAGES.memory().title(), fluctlight);
		Message memory = MESSAGES.memory().value(formatBytes(usedBytes), formatBytes(allocatedBytes), percent, formatBytes(maxBytes));
		String value = texts.resolve(memory, fluctlight);

		embed.addField(title, value, true);
	}

	private void addCpuField(EmbedBuilder embed, Fluctlight fluctlight) {
		String processLoad = resolveProcessLoad();

		int cores = Runtime.getRuntime().availableProcessors();

		String title = texts.resolve(MESSAGES.cpu().title(), fluctlight);
		String value = texts.resolve(MESSAGES.cpu().value(processLoad, cores), fluctlight);

		embed.addField(title, value, true);
	}

	private void addJavaField(EmbedBuilder embed, Fluctlight fluctlight) {
		String runtimeName = System.getProperty("java.runtime.name");
		String runtimeVersion = System.getProperty("java.runtime.version");
		String runtime = joinNonBlank(runtimeName, runtimeVersion, System.getProperty("java.version"));
		String vendor = System.getProperty("java.vendor");
		String vm = System.getProperty("java.vm.name");

		String title = texts.resolve(MESSAGES.java().title(), fluctlight);
		Message java = MESSAGES.java().value(nullToFallback(runtime), nullToFallback(vendor), nullToFallback(vm));
		String value = texts.resolve(java, fluctlight);

		embed.addField(title, value, false);
	}

	private void addOsField(EmbedBuilder embed, Fluctlight fluctlight) {
		String name = System.getProperty("os.name");
		String version = System.getProperty("os.version");
		String arch = System.getProperty("os.arch");

		String title = texts.resolve(MESSAGES.os().title(), fluctlight);
		String osValue = joinNonBlank(name, version, arch);
		String value = texts.resolve(MESSAGES.os().value(nullToFallback(osValue)), fluctlight);

		embed.addField(title, value, false);
	}

	private void addLocaleField(EmbedBuilder embed, Fluctlight fluctlight) {
		DiscordLocale defaultLocale = settingsProvider.getObject().getLocale();
		Collection<DiscordLocale> availableLocales = languagePersistence.getAvailableLanguages();
		List<DiscordLocale> available = availableLocales == null ? new ArrayList<>() : new ArrayList<>(availableLocales);
		available.removeIf(Objects::isNull);
		available.sort(Comparator.comparing(DiscordLocale::getLocale));

		String title = texts.resolve(MESSAGES.locale().title(), fluctlight);
		String defaultValue = defaultLocale != null ? defaultLocale.getLocale() : UNKNOWN;
		String availableValue = available.isEmpty()
				? UNKNOWN
				: String.join(", ", available.stream().map(DiscordLocale::getLocale).toList());

		String value = texts.resolve(MESSAGES.locale().value(defaultValue, availableValue), fluctlight);

		embed.addField(title, value, false);
	}

	private static String formatBytes(long bytes) {
		if (bytes < 0) return UNKNOWN;

		final long kb = 1024;
		final long mb = kb * 1024;
		final long gb = mb * 1024;

		if (bytes >= gb) return String.format("%.2f GB", bytes / (double) gb);
		if (bytes >= mb) return String.format("%.2f MB", bytes / (double) mb);
		if (bytes >= kb) return String.format("%.2f KB", bytes / (double) kb);

		return bytes + " B";
	}

	private static String joinNonBlank(String primary, String secondary, String fallback) {
		String value = joinNonBlank(primary, secondary);

		return (value == null || value.isBlank()) ? fallback : value;
	}

	private static String joinNonBlank(String first, String second) {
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

	private static String nullToFallback(String value) {
		return (value == null || value.isBlank()) ? UNKNOWN : value;
	}

	private static String resolveProcessLoad() {
		if (!(ManagementFactory.getOperatingSystemMXBean() instanceof OperatingSystemMXBean osBean)) return UNKNOWN;

		double load = osBean.getProcessCpuLoad();
		if (load < 0) return UNKNOWN;

		return String.format(Locale.ROOT, "%.1f%%", load * 100.0);
	}
}
