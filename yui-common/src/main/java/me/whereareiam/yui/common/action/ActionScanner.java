package me.whereareiam.yui.common.action;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.common.scanner.BaseContextScanner;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.core.MethodIntrospector;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Finds the methods annotated with {@link Action} among the beans of a context, Yui's own or a plugin's, and offers
 * each in {@link ActionRegistry}, a plugin's under its id. A method that is not public, takes something else than an
 * {@link ActionContext} and an input, or names an action taken already, stops the context from starting.
 */
@Component
public class ActionScanner extends BaseContextScanner {
	private static final Pattern NAME = Pattern.compile("[a-z0-9][a-z0-9-]*");

	private final @NotNull ActionRegistry registry;

	public ActionScanner(@NotNull ApplicationContext rootCtx, @NotNull ActionRegistry registry) {
		super(rootCtx);
		this.registry = registry;
	}

	@Override
	public void scan(@NotNull ApplicationContext ctx) {
		String owner = owner(ctx);
		for (String name : ctx.getBeanDefinitionNames()) {
			try {
				offer(owner, ctx.getBean(name));
			} catch (BeansException ignored) {
				// A definition that makes no bean, such as an abstract one, offers no action.
			}
		}
	}

	/**
	 * Removes the actions a stopping plugin offered.
	 *
	 * @param owner the plugin's id
	 */
	public void forget(@NotNull String owner) {
		registry.unregister(owner);
	}

	private <B> void offer(@Nullable String owner, B bean) {
		Map<Method, Action> actions = MethodIntrospector.selectMethods(
				bean.getClass(),
				(MethodIntrospector.MetadataLookup<Action>) method -> AnnotatedElementUtils.findMergedAnnotation(method, Action.class)
		);
		actions.forEach((method, action) -> registry.register(offered(owner, action.value(), bean, method)));
	}

	private static <B> ActionRegistry.Offered<?> offered(@Nullable String owner, String name, B bean, Method method) {
		if (!NAME.matcher(name).matches())
			throw new IllegalStateException("An action's name holds only lower-case letters, digits and -: " + name + " of " + method);
		if (!Modifier.isPublic(method.getModifiers()))
			throw new IllegalStateException("A method annotated with @Action must be public: " + method);

		Class<?>[] parameters = method.getParameterTypes();
		if (parameters.length == 0 || parameters.length > 2 || parameters[0] != ActionContext.class)
			throw new IllegalStateException("A method annotated with @Action takes an ActionContext and then its input, if any: " + method);

		if (parameters.length == 1) {
			ActionRegistry.Call<Void> call = (context, none) -> method.invoke(bean, context);

			return new ActionRegistry.Offered<>(owner, name, Void.class, call, method.toString());
		}

		return offered(owner, name, parameters[1], bean, method);
	}

	private static <B, I> ActionRegistry.Offered<I> offered(@Nullable String owner, String name, Class<I> input, B bean, Method method) {
		ActionRegistry.Call<I> call = (context, given) -> method.invoke(bean, context, given);

		return new ActionRegistry.Offered<>(owner, name, input, call, method.toString());
	}

	// A plugin's context holds its ExtensionContext; Yui's own holds none.
	private static @Nullable String owner(ApplicationContext ctx) {
		ExtensionContext extension = ctx.getBeanProvider(ExtensionContext.class).getIfAvailable();

		return extension == null ? null : extension.descriptor().getId();
	}
}
