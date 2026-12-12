package me.whereareiam.yui.common.authority;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.common.authority.access.DefaultChannelAccess;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * The channels a plugin keeps through {@link me.whereareiam.yui.api.authority.ChannelAccess}, let go when it stops: their
 * overwrites stay as they are until it keeps them again.
 */
@Component
@Order(8)
@RequiredArgsConstructor
class ChannelAccessPart implements PluginPart {
	private final @NotNull DefaultChannelAccess access;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		String id = extension.descriptor().getId();
		return () -> access.releaseAll(id);
	}
}
