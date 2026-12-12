package me.whereareiam.yui.common.service.lifecycle;

import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.common.plugin.PluginStage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.context.support.GenericApplicationContext;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Runs {@link ReloadablesPart} on Onboarding, which exports a {@link Reloadable}, and Interests, which depends on it and
 * so receives that bean from Chassis beside its own.
 */
class ReloadablesPartTest {
	private final PluginStage plugins = new PluginStage();
	private final ReloadableRegistry registry = new ReloadableRegistry(new StaticListableBeanFactory().getBeanProvider(Reloadable.class));
	private final ReloadablesPart part = new ReloadablesPart(registry, plugins.contexts());

	@AfterEach
	void tearDown() {
		plugins.close();
	}

	@Test
	void aDependencysExportedReloadable_StaysWhenItsDependentStops() throws Exception {
		Reloadable verified = () -> { };
		Reloadable topics = () -> { };
		GenericApplicationContext onboarding = plugins.context();
		onboarding.registerBean("verified", Reloadable.class, () -> verified);
		onboarding.refresh();
		part.attach(onboarding, plugins.start("onboarding", onboarding));

		GenericApplicationContext interests = plugins.context();
		plugins.handDown(interests, onboarding, "verified");
		interests.registerBean("topics", Reloadable.class, () -> topics);
		interests.refresh();
		AutoCloseable attached = part.attach(interests, plugins.start("interests", interests, "onboarding"));

		assertEquals(List.of(verified, topics), List.copyOf(registry.getAll()));

		attached.close();

		assertEquals(List.of(verified), List.copyOf(registry.getAll()));
	}
}
