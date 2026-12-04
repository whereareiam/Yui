package me.whereareiam.yui.adapter.command.executor.plugin.view;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.yui.adapter.command.message.GeneratedCommandMessages;
import me.whereareiam.yui.adapter.command.message.PluginMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The lines {@code /plugin} lists plugins in, numbered from one: a plugin's name and version, with its authors indented
 * below where it names any; after a rescan, why a plugin waits or failed.
 */
@Component
@RequiredArgsConstructor
public class PluginLines {
	private static final PluginMessages.Lines MESSAGES = new GeneratedCommandMessages().plugin().lines();
	private static final String INDENT = "    ";

	private final @NotNull TextService texts;

	/**
	 * @param plugins the listed plugins, in their order
	 * @param reader  the member the list is shown to, whose language it is in
	 * @return a line each, its authors below it
	 */
	public @NotNull List<String> of(@NotNull List<InstalledExtension> plugins, @NotNull Fluctlight reader) {
		List<String> lines = new ArrayList<>();
		for (int i = 0; i < plugins.size(); i++) {
			InstalledExtension plugin = plugins.get(i);
			String line = texts.resolve(MESSAGES.line(i + 1, name(plugin), version(plugin)), reader);
			String authors = authors(plugin);

			lines.add(authors.isEmpty() ? line : line + "\n" + INDENT + texts.resolve(MESSAGES.authors(authors), reader));
		}

		return lines;
	}

	/**
	 * @param plugins the plugins that wait or failed, in their order
	 * @param reader  the member the list is shown to, whose language it is in
	 * @return a line each, with what the plugin waits for or why it failed
	 */
	public @NotNull List<String> waiting(@NotNull List<InstalledExtension> plugins, @NotNull Fluctlight reader) {
		List<String> lines = new ArrayList<>();
		for (int i = 0; i < plugins.size(); i++)
			lines.add(texts.resolve(MESSAGES.waiting(i + 1, name(plugins.get(i)), reason(plugins.get(i))), reader));

		return lines;
	}

	private static String name(InstalledExtension plugin) {
		return plugin.getDescriptor() == null ? plugin.getId() : plugin.getDescriptor().getName();
	}

	private static String version(InstalledExtension plugin) {
		ExtensionDescriptor descriptor = plugin.getDescriptor();

		return descriptor == null ? "?" : descriptor.getVersion().toString();
	}

	private static String authors(InstalledExtension plugin) {
		return plugin.getDescriptor() == null ? "" : String.join(", ", plugin.getDescriptor().getAuthors());
	}

	private static String reason(InstalledExtension plugin) {
		if (plugin.getFailure() != null) return String.valueOf(plugin.getFailure().getMessage());

		return String.join(", ", plugin.getWaitingFor());
	}
}
