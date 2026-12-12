package me.whereareiam.yui.common.service.lifecycle;

import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.plugin.PluginAttachment;
import me.whereareiam.yui.common.plugin.PluginStage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Runs {@link ReloadablesPart} on plugins made by Chassis: Onboarding exports a {@link Reloadable}, and Interests,
 * which depends on it, receives that bean beside its own.
 */
class ReloadablesPartTest {
	@TempDir
	Path folder;

	private final ReloadableRegistry registry = new ReloadableRegistry(new StaticListableBeanFactory().getBeanProvider(Reloadable.class));
	private PluginStage plugins;

	@BeforeEach
	void setUp() {
		plugins = new PluginStage(new ReloadablesPart(registry), folder);
	}

	@AfterEach
	void tearDown() throws Exception {
		plugins.close();
	}

	@Test
	void aDependencysExportedReloadable_StaysWhenItsDependentStops() throws Exception {
		plugins.start(new PluginStage.Plugin("onboarding", Onboarding.class, List.of(Verified.class.getPackageName()), List.of()));
		plugins.start(new PluginStage.Plugin("interests", Interests.class, List.of(), List.of("onboarding")));

		assertEquals(List.of(Verified.class, Topics.class), types());

		plugins.stop("interests");

		assertEquals(List.of(Verified.class), types());
	}

	private List<Class<?>> types() {
		return registry.getAll().stream().<Class<?>>map(Object::getClass).toList();
	}

	static final class Verified implements Reloadable {
		@Override
		public void reload() {
		}
	}

	static final class Topics implements Reloadable {
		@Override
		public void reload() {
		}
	}

	@Configuration(proxyBeanMethods = false)
	@Import(PluginAttachment.class)
	static class Onboarding {
		@Bean
		Verified verified() {
			return new Verified();
		}
	}

	@Configuration(proxyBeanMethods = false)
	@Import(PluginAttachment.class)
	static class Interests {
		@Bean
		Topics topics() {
			return new Topics();
		}
	}
}
