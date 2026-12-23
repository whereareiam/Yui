package me.whereareiam.yui.common.command.config;

import me.whereareiam.yui.api.model.config.Audiences;
import me.whereareiam.yui.common.configuration.DefaultConfigProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

/**
 * Reads {@code audiences.yml}; Yui's own audiences, {@code operator} and {@code moderator}, are there unless the file
 * changes them.
 */
@Component
@DependsOn("atlasProvider")
public class AudiencesProvider extends DefaultConfigProvider<Audiences> {
	@Autowired
	private AudiencesTemplate template;

	@Override
	protected Audiences load() {
		return read("audiences", template.supply(new Audiences()));
	}

	@Override
	public Class<Audiences> getObjectType() {
		return Audiences.class;
	}
}
