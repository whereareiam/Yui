package me.whereareiam.yui.common.authority;

import me.whereareiam.yui.api.model.config.channels.AuthoritySettings;
import me.whereareiam.yui.common.config.provider.DefaultConfigProvider;
import me.whereareiam.yui.common.config.template.AuthorityTemplate;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

/**
 * Reads {@code authority.yml}. Its {@code confirmations} may name a channel of {@code channels/}, so the folder is read
 * again first on {@code /yui reload}.
 */
@Component
@DependsOn({"atlasProvider", "channelsProvider"})
public class AuthorityProvider extends DefaultConfigProvider<AuthoritySettings> {
	@Autowired
	private AuthorityTemplate template;

	@Override
	protected @NotNull AuthoritySettings load() {
		AuthoritySettings settings = read("authority", template.supply(new AuthoritySettings()));
		if (settings.getMassTake() < 0)
			throw new IllegalStateException("authority.yml: mass-take is 0 or more, not " + settings.getMassTake());

		return settings;
	}

	@Override
	public Class<AuthoritySettings> getObjectType() {
		return AuthoritySettings.class;
	}
}
