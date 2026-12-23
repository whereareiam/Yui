package me.whereareiam.yui.common.scanner;

import lombok.RequiredArgsConstructor;
import lombok.experimental.Delegate;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.annotation.journey.JourneyConfiguration;
import me.whereareiam.yui.api.annotation.journey.JourneyGroup;
import me.whereareiam.yui.api.annotation.journey.JourneyStep;
import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import me.whereareiam.yui.api.journey.definition.descriptor.model.JourneyStepDescriptor;
import me.whereareiam.yui.api.journey.definition.group.JourneyGroupDefinition;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.common.journey.JourneyDefinitionRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;

/**
 * Finds the journey steps, groups and configurations among the beans of a context, Yui's own or a plugin's, by
 * their {@link JourneyStep}, {@link JourneyGroup} and {@link JourneyConfiguration} annotations, and registers them
 * with the {@link JourneyDefinitionRegistry}. A bean annotated as a step or a group must implement its definition;
 * a configuration may be the annotation alone.
 */
@Slf4j
@Component
public class JourneyAnnotationScanner extends BaseContextScanner {
	private final JourneyDefinitionRegistry definitionRegistry;

	public JourneyAnnotationScanner(@NotNull ApplicationContext rootCtx, @NotNull JourneyDefinitionRegistry definitionRegistry) {
		super(rootCtx);
		this.definitionRegistry = definitionRegistry;
	}

	@Override
	public void scan(@NotNull ApplicationContext ctx) {
		for (String beanName : ctx.getBeanDefinitionNames()) {
			Object bean;
			try {
				bean = ctx.getBean(beanName);
			} catch (BeansException ignored) {
				// A definition that makes no bean, such as an abstract one, holds no journey.
				continue;
			}

			register(ctx, bean);
		}
	}

	private <B> void register(ApplicationContext ctx, B bean) {
		Class<?> targetClass = AopUtils.getTargetClass(bean);

		JourneyStep step = AnnotatedElementUtils.findMergedAnnotation(targetClass, JourneyStep.class);
		if (step != null) registerStep(ctx, step, bean, targetClass);

		JourneyGroup group = AnnotatedElementUtils.findMergedAnnotation(targetClass, JourneyGroup.class);
		if (group != null) registerGroup(ctx, group, bean, targetClass);

		JourneyConfiguration configuration = AnnotatedElementUtils.findMergedAnnotation(targetClass, JourneyConfiguration.class);
		if (configuration != null) registerConfiguration(ctx, configuration, bean);
	}

	private <B> void registerStep(ApplicationContext ctx, JourneyStep step, B bean, Class<?> targetClass) {
		if (!(bean instanceof JourneyStepDefinition<?> definition))
			throw new IllegalStateException(
					"Bean annotated with @JourneyStep must implement JourneyStepDefinition: " + targetClass.getName());

		definitionRegistry.registerStep(
				ctx,
				step.journeyId(),
				new JourneyStepDescriptor<>(step.stepId(), definition, step.groupId(), step.order())
		);
		log.debug("Registered journey step {}:{}", step.journeyId(), step.stepId());
	}

	private <B> void registerGroup(ApplicationContext ctx, JourneyGroup group, B bean, Class<?> targetClass) {
		if (!(bean instanceof JourneyGroupDefinition<?> definition))
			throw new IllegalStateException(
					"Bean annotated with @JourneyGroup must implement JourneyGroupDefinition: " + targetClass.getName());

		definitionRegistry.registerGroup(ctx, group.journeyId(), group.groupId(), group.order(), definition);
		log.debug("Registered journey group {}:{}", group.journeyId(), group.groupId());
	}

	private <B> void registerConfiguration(ApplicationContext ctx, JourneyConfiguration annotation, B bean) {
		JourneyConfigurationDefinition configuration = bean instanceof JourneyConfigurationDefinition definition
				? new AnnotationMergedConfigurationDefinition(definition, annotation)
				: new AnnotationOnlyConfigurationDefinition(annotation);

		definitionRegistry.registerConfiguration(ctx, annotation.journeyId(), configuration);
		log.debug("Registered journey configuration for {}", annotation.journeyId());
	}

	/**
	 * A configuration bean, asked everything itself but the session store its annotation names.
	 */
	@RequiredArgsConstructor
	private static final class AnnotationMergedConfigurationDefinition implements JourneyConfigurationDefinition {
		@Delegate(excludes = SessionStore.class)
		private final @NotNull JourneyConfigurationDefinition delegate;
		private final @NotNull JourneyConfiguration annotation;

		@Override
		public @Nullable String sessionStore() {
			if (!annotation.sessionStore().isBlank()) return annotation.sessionStore();

			return delegate.sessionStore();
		}

		private interface SessionStore {
			@Nullable String sessionStore();
		}
	}

	private record AnnotationOnlyConfigurationDefinition(JourneyConfiguration annotation)
			implements JourneyConfigurationDefinition {
		@Override
		public @Nullable String sessionStore() {
			if (annotation.sessionStore().isBlank()) return null;

			return annotation.sessionStore();
		}
	}
}
