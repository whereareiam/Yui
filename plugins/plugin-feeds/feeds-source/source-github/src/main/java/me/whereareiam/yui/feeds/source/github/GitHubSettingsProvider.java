package me.whereareiam.yui.feeds.source.github;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.feeds.source.github.model.GitHubSettings;
import org.springframework.stereotype.Component;

/**
 * Reads {@code settings.yml}.
 */
@Component
public class GitHubSettingsProvider extends PluginConfigProvider<GitHubSettings> {
	@Override
	protected GitHubSettings load() {
		return read("settings", new GitHubSettings());
	}

	@Override
	public Class<GitHubSettings> getObjectType() {
		return GitHubSettings.class;
	}
}
