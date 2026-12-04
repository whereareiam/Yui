package me.whereareiam.yui.common.scanner;

import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.core.MethodIntrospector;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Finds the methods annotated with {@link ComponentListener} among the beans of a context, Yui's own or a plugin's,
 * and registers each as the handler of its path with the context's {@link InteractionService}, so a plugin's paths
 * carry its id.
 *
 * <p>A listener method is public and takes the interaction event, or the member's {@link Fluctlight} and then the
 * event; an annotated method of another shape is left out, and one that is not public is refused. A listener that
 * fails is logged, and the interaction goes unanswered as it would without the listener.</p>
 */
@Slf4j
@Component
public class ComponentListenerScanner extends BaseContextScanner {
	private final InteractionService interactions;
	private final FluctlightService fluctlightService;

	public ComponentListenerScanner(
			@NotNull InteractionService interactions,
			@NotNull ApplicationContext rootCtx,
			@NotNull FluctlightService fluctlightService
	) {
		super(rootCtx);
		this.interactions = interactions;
		this.fluctlightService = fluctlightService;
	}

	@Override
	public void scan(@NotNull ApplicationContext ctx) {
		InteractionService target = ctx.getBeanProvider(InteractionService.class).getIfUnique(() -> interactions);

		for (String name : ctx.getBeanDefinitionNames()) {
			Object bean;
			try {
				bean = ctx.getBean(name);
			} catch (BeansException ignored) {
				// A definition that makes no bean, such as an abstract one, holds no listener.
				continue;
			}

			registerListeners(target, bean);
		}
	}

	private <B> void registerListeners(InteractionService target, B bean) {
		Map<Method, ComponentListener> listeners = MethodIntrospector.selectMethods(
				bean.getClass(),
				(MethodIntrospector.MetadataLookup<ComponentListener>) method ->
						AnnotatedElementUtils.findMergedAnnotation(method, ComponentListener.class)
		);

		listeners.forEach((method, listener) -> register(target, listener.value(), bean, method));
	}

	private <B> void register(InteractionService target, String path, B bean, Method method) {
		Class<?>[] parameters = method.getParameterTypes();
		boolean takesEvent = parameters.length == 1 && isEvent(parameters[0]);
		boolean takesFluctlightAndEvent = parameters.length == 2 && parameters[0] == Fluctlight.class && isEvent(parameters[1]);
		if (!takesEvent && !takesFluctlightAndEvent) return;

		if (!Modifier.isPublic(method.getModifiers()))
			throw new IllegalStateException("A method annotated with @ComponentListener must be public: " + method);

		Class<?> event = parameters[parameters.length - 1];
		Consumer<GenericComponentInteractionCreateEvent> handler = takesEvent
				? received -> call(method, () -> method.invoke(bean, received))
				: received -> callWithFluctlight(bean, method, received);

		target.registerHandler(path, event.asSubclass(GenericComponentInteractionCreateEvent.class), handler::accept);
	}

	private <B> void callWithFluctlight(B bean, Method method, GenericComponentInteractionCreateEvent event) {
		fluctlightService.get(event.getUser().getIdLong())
				.ifPresent(fluctlight -> call(method, () -> method.invoke(bean, fluctlight, event)));
	}

	private void call(Method method, Invocation invocation) {
		try {
			invocation.invoke();
		} catch (InvocationTargetException e) {
			log.error("Component listener {} failed", method, e.getCause());
		} catch (IllegalAccessException e) {
			log.error("Component listener {} cannot be called", method, e);
		}
	}

	/** One call of a listener method, which may fail as the method or as an inaccessible one. */
	@FunctionalInterface
	private interface Invocation {
		void invoke() throws IllegalAccessException, InvocationTargetException;
	}

	private static boolean isEvent(Class<?> parameter) {
		return GenericComponentInteractionCreateEvent.class.isAssignableFrom(parameter);
	}
}
