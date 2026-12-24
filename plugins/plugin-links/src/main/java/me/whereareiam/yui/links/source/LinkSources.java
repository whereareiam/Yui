package me.whereareiam.yui.links.source;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.plugin.collection.CollectedBean;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.links.api.LinkSource;
import me.whereareiam.yui.links.api.model.LinkTarget;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Finds the plugin that links a target.
 */
@Component
@RequiredArgsConstructor
public class LinkSources {
	private final @NotNull PluginCollection<LinkSource> sources;

	/**
	 * @param target a target, as a file or a button of an older message has it
	 * @return the source that links it, or empty while no running plugin does
	 */
	public @NotNull Optional<LinkSource> find(@NotNull LinkTarget target) {
		return sources.all().stream()
				.filter(source -> source.getPlugin().equals(target.getPlugin()))
				.map(CollectedBean::getBean)
				.filter(source -> source.names().contains(target.getName()))
				.findFirst();
	}
}
