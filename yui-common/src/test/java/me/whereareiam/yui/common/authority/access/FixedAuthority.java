package me.whereareiam.yui.common.authority.access;

import me.whereareiam.yui.api.model.config.channels.AuthoritySettings;
import me.whereareiam.yui.common.authority.AuthorityProvider;
import org.jetbrains.annotations.NotNull;

/**
 * An {@link AuthorityProvider} that gives a fixed {@code authority.yml}, without a file.
 */
final class FixedAuthority extends AuthorityProvider {
	private final @NotNull AuthoritySettings settings;

	FixedAuthority(@NotNull AuthoritySettings settings) {
		this.settings = settings;
	}

	@Override
	protected @NotNull AuthoritySettings load() {
		return settings;
	}
}
