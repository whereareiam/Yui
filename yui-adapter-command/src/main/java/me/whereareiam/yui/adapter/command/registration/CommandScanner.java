package me.whereareiam.yui.adapter.command.registration;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Command;
import org.jetbrains.annotations.NotNull;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Utility for locating Yui command containers in a Spring context.
 * <p>
 * A command container is any bean that:
 * <ul>
 *   <li>Has a class-level {@link Command} annotation, OR</li>
 *   <li>Has at least one method annotated with {@link Command}</li>
 * </ul>
 * Method-level {@link Command} annotations are discovered later by the
 * Cloud/Yui annotation parser.
 */
@Component
@RequiredArgsConstructor
public class CommandScanner {
	private final @NotNull ApplicationContext ctx;

	/**
	 * Finds the command container bean of a class in Yui's context.
	 *
	 * @param commandClass the container's class, behind any proxy
	 * @return the bean, or empty when Yui's context holds no command container of that class
	 */
	public @NotNull Optional<Object> findCommand(@NotNull Class<?> commandClass) {
		Collection<Object> containers = findCommands(ctx.getBeansOfType(Object.class).values());
		for (Object container : containers) {
			Class<?> targetClass = AopUtils.getTargetClass(container);
			if (targetClass.equals(commandClass)) return Optional.of(container);
		}

		return Optional.empty();
	}

	/**
	 * Finds the command containers among beans.
	 *
	 * @param beans the beans, such as a context's own
	 * @return the command containers among them
	 */
	public @NotNull Collection<Object> findCommands(@NotNull Collection<?> beans) {
		Collection<Object> containers = new ArrayList<>();
		for (Object bean : beans) {
			Class<?> targetClass = AopUtils.getTargetClass(bean);

			// Check for type-level @Command annotation
			if (AnnotationUtils.findAnnotation(targetClass, Command.class) != null) {
				containers.add(bean);
				continue;
			}

			if (declaresCommandMethod(targetClass)) containers.add(bean);
		}

		return containers;
	}

	// Whether a method of the class itself carries @Command; Spring hands its methods over.
	private boolean declaresCommandMethod(Class<?> targetClass) {
		List<Method> commandMethods = new ArrayList<>();
		ReflectionUtils.doWithLocalMethods(targetClass, method -> {
			if (AnnotationUtils.findAnnotation(method, Command.class) != null) commandMethods.add(method);
		});

		return !commandMethods.isEmpty();
	}
}

