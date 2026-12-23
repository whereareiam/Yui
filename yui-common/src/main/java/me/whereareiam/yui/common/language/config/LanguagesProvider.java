package me.whereareiam.yui.common.language.config;

import me.whereareiam.yui.api.language.model.config.Languages;
import me.whereareiam.yui.common.configuration.DefaultConfigProvider;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

/**
 * Reads {@code languages.yml}. Without a file no language is listed, and Yui offers only its default locale.
 */
@Component
@DependsOn("atlasProvider")
public class LanguagesProvider extends DefaultConfigProvider<Languages> {
	@Override
	protected Languages load() {
		return read("languages", new Languages());
	}

	@Override
	public Class<Languages> getObjectType() {
		return Languages.class;
	}
}
