package me.whereareiam.yui.api.plugin.optional;

import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.type.ExtensionState;
import me.whereareiam.yui.api.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

import java.util.Map;
import java.util.Objects;

/**
 * Whether the plugin a {@link WithPlugin} names runs, asked of Yui's plugins as the plugin's context is made; the plugin
 * must list it among its dependencies, so that its classes are visible once it runs.
 */
public final class WithPluginCondition implements Condition {
	@Override
	public boolean matches(@NotNull ConditionContext context, @NotNull AnnotatedTypeMetadata metadata) {
		Map<String, Object> attributes = Objects.requireNonNull(metadata.getAnnotationAttributes(WithPlugin.class.getName()));
		String id = (String) attributes.get("value");
		ConfigurableListableBeanFactory beans = Objects.requireNonNull(context.getBeanFactory());

		ExtensionDescriptor own = beans.getBean(ExtensionDescriptor.class);
		if (own.getDependencies().stream().noneMatch(dependency -> dependency.getId().equals(id)))
			throw new IllegalStateException("A bean of '" + own.getId() + "' needs the plugin '" + id + "', which it does not list "
					+ "among its dependencies");

		return beans.getBean(PluginManager.class).find(id).map(plugin -> plugin.getState() == ExtensionState.ENABLED).orElse(false);
	}
}
