package me.whereareiam.yui.common.plugin;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.chassis.adapter.spring.ExtensionBeans;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;

import java.util.ArrayList;
import java.util.List;

/**
 * The beans a plugin's context holds of its own, which every plugin part registers.
 *
 * <p>Chassis hands a dependency's exported beans down into its dependent's context, as the same objects. A part that
 * took every bean of a type from a dependent's context would register the dependency's beans a second time, and take
 * them away from the dependency when the dependent stops. Chassis's {@link ExtensionBeans} leaves out what it put
 * there.</p>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class OwnBeans {
	/**
	 * Gives a plugin's own beans of a type, without those its dependencies handed it.
	 *
	 * @param plugin the plugin's context
	 * @param type   the type of bean
	 * @return the beans, in the order of the plugin's context, those with {@code @Order} by it
	 */
	public static <T> @NotNull List<T> of(@NotNull ApplicationContext plugin, @NotNull Class<T> type) {
		List<T> own = new ArrayList<>(plugin.getBean(ExtensionBeans.class).ofType(type).values());
		AnnotationAwareOrderComparator.sort(own);

		return List.copyOf(own);
	}
}
