package me.whereareiam.yui.common.plugin.part;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.conditia.ConditionScope;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.model.config.Audiences;
import me.whereareiam.yui.api.permission.AudienceDefaults;
import me.whereareiam.yui.common.plugin.OwnBeans;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A plugin's condition types and its audiences (its {@link AudienceDefaults} under
 * {@code plugins/<id>/audiences.yml}), in a Conditia scope of its id, so they are named {@code <id>:<name>}
 * ({@code audience: onboarding:verified}) and go with it.
 */
@Component
@Order(2)
@RequiredArgsConstructor
class ConditionsPart implements PluginPart {
	private final @NotNull Conditions conditions;
	private final @NotNull ConfigReader reader;

	@Override
	public AutoCloseable attach(ApplicationContext plugin, ExtensionContext extension) {
		ConditionScope scope = conditions.scope(extension.descriptor().getId());
		for (ConditionType<?> type : OwnBeans.of(plugin, ConditionType.class)) scope.register(type);

		audiences(plugin).all().forEach(scope::name);

		return scope;
	}

	// The plugin's own defaults (not Yui's, nor those its dependencies hand it), under what its file says.
	private Audiences audiences(ApplicationContext plugin) {
		Map<String, Requirements> defaults = new LinkedHashMap<>();
		for (AudienceDefaults owned : OwnBeans.of(plugin, AudienceDefaults.class)) defaults.putAll(owned.defaults().all());

		return reader.read(plugin.getBean(ConfigPath.class).resolve("audiences"), new Audiences(defaults));
	}
}
