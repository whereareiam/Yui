package me.whereareiam.yui.api.plugin.optional;

import org.springframework.context.annotation.Conditional;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Makes a bean of a plugin exist only while a plugin it lists under {@code optionalDependencies} runs, such as a tool
 * for Assistant's agents in a plugin that also works without Assistant. Yui decides it from the class's annotations
 * alone, so a class that implements a type of the optional plugin is never loaded while that plugin is absent.
 *
 * <pre>{@code
 * @Component
 * @WithPlugin("assistant")
 * public class OpenTool implements AssistantTool { ... }
 * }</pre>
 *
 * <p>The plugin starts after the optional one, so it gets the bean when that one runs as it starts; it stops with the
 * optional one, and starts again without the bean. A plugin it does not list among its dependencies stops it from
 * starting.</p>
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Conditional(WithPluginCondition.class)
public @interface WithPlugin {
	/**
	 * @return the id of the optional plugin
	 */
	String value();
}
