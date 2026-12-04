package me.whereareiam.yui.api.plugin;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FullyQualifiedAnnotationBeanNameGenerator;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.AliasFor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a plugin's main class: the Spring configuration of the plugin's context, which scans the main class's package
 * unless {@link #scan()} names others, and attaches the plugin to Yui. A main class without it fails to load.
 *
 * <p>A scanned bean is named by its class's full name, so a plugin's {@code SettingsProvider} never shadows Yui's
 * bean of the same short name, which the plugin's context would otherwise hide from it.</p>
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Configuration
@ComponentScan(nameGenerator = FullyQualifiedAnnotationBeanNameGenerator.class)
@Import({PluginBeans.class, PluginAttachment.class})
public @interface Plugin {
	/**
	 * @return the packages to scan; empty scans the main class's package and its subpackages
	 */
	@AliasFor(annotation = ComponentScan.class, attribute = "basePackages")
	String[] scan() default {};
}
