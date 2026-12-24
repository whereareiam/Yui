package me.whereareiam.yui.links.source;

import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.links.api.LinkSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The {@link LinkSource} beans of the plugins that depend on {@code links}, which Yui collects as they start and takes
 * away as they stop.
 */
@Configuration
public class SourceCollection {
	/**
	 * @return the collection Yui fills with the dependents' sources
	 */
	@Bean
	public PluginCollection<LinkSource> collectedSources() {
		return new PluginCollection<>(LinkSource.class);
	}
}
