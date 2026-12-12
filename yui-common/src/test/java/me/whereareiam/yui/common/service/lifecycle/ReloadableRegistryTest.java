package me.whereareiam.yui.common.service.lifecycle;

import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.common.plugin.PluginStage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.context.support.GenericApplicationContext;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReloadableRegistryTest {
	private final List<String> reloaded = new ArrayList<>();
	private final StaticListableBeanFactory yui = new StaticListableBeanFactory();
	private final ReloadableRegistry registry = new ReloadableRegistry(yui.getBeanProvider(Reloadable.class));

	@Test
	void yuisReloadables_AreFoundByType_AndReloadStageByStage() {
		yui.addBean("embeds", new Recorded("embeds", Reloadable.Stage.USE));
		yui.addBean("audiences", new Recorded("audiences", Reloadable.Stage.NAME));
		yui.addBean("settings", new Recorded("settings", Reloadable.Stage.FILE));

		registry.getAll().forEach(Reloadable::reload);

		assertEquals(List.of("settings", "audiences", "embeds"), reloaded);
	}

	@Test
	void aPluginsReloadables_ComeWithItsPart_AfterYuisOfTheirStage_AndGoWithIt() throws Exception {
		yui.addBean("settings", new Recorded("settings", Reloadable.Stage.FILE));
		yui.addBean("embeds", new Recorded("embeds", Reloadable.Stage.USE));
		PluginStage plugins = new PluginStage();
		GenericApplicationContext plugin = plugins.context();
		plugin.registerBean("greetings", Recorded.class, () -> new Recorded("greetings", Reloadable.Stage.USE));
		plugin.registerBean("greetingSettings", Recorded.class, () -> new Recorded("greeting settings", Reloadable.Stage.FILE));
		plugin.refresh();

		AutoCloseable attached = new ReloadablesPart(registry, plugins.contexts()).attach(plugin, plugins.start("greeting", plugin));
		registry.getAll().forEach(Reloadable::reload);
		attached.close();
		plugins.close();

		assertEquals(List.of("settings", "greeting settings", "embeds", "greetings"), reloaded);
		assertEquals(2, registry.getAll().size());
	}

	private final class Recorded implements Reloadable {
		private final String name;
		private final Stage stage;

		private Recorded(String name, Stage stage) {
			this.name = name;
			this.stage = stage;
		}

		@Override
		public void reload() {
			reloaded.add(name);
		}

		@Override
		public Stage stage() {
			return stage;
		}
	}
}
