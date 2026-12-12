package me.whereareiam.yui.common.plugin;

import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.Ordered;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Runs {@link CollectionsPart} on plugin contexts as Chassis makes them: Assistant declares a collection of tools and
 * offers a tool of its own, which Chassis hands down, with the collection, into the context of each plugin depending
 * on it; Tickets and Faq depend on Assistant and bring tools of their own.
 */
class CollectionsPartTest {
	private final PluginStage stage = new PluginStage();
	private final CollectionsPart part = new CollectionsPart(stage.contexts());
	private PluginCollection<Tool> tools;
	private GenericApplicationContext assistant;

	@BeforeEach
	void setUp() {
		tools = new PluginCollection<>(Tool.class);
		assistant = stage.context();
		assistant.registerBean("tools", PluginCollection.class, () -> tools);
		assistant.registerBean("summary", Tool.class, () -> new Tool("summary", 0));
		assistant.refresh();
		part.attach(assistant, stage.start("assistant", assistant));
	}

	@AfterEach
	void tearDown() {
		stage.close();
	}

	@Test
	void aDependentsTools_AreCollectedInItsOrder() {
		attach("tickets", new Tool("close", 2), new Tool("open", 1));

		assertEquals(List.of("tickets:open", "tickets:close"), collected());
	}

	@Test
	void dependents_AreCollectedInTheOrderTheyStarted() {
		attach("tickets", new Tool("open", 0));
		attach("faq", new Tool("answer", 0));

		assertEquals(List.of("tickets:open", "faq:answer"), collected());
	}

	@Test
	void aStoppedDependent_LeavesTheCollection() throws Exception {
		AutoCloseable tickets = attach("tickets", new Tool("open", 0));
		attach("faq", new Tool("answer", 0));

		tickets.close();

		assertEquals(List.of("faq:answer"), collected());
	}

	@Test
	void aRestartedDependent_ComesAfterThoseStillRunning() throws Exception {
		AutoCloseable tickets = attach("tickets", new Tool("open", 0));
		attach("faq", new Tool("answer", 0));

		tickets.close();
		attach("tickets", new Tool("open", 0));

		assertEquals(List.of("faq:answer", "tickets:open"), collected());
	}

	@Test
	void aPluginNotDependingOnTheDeclaringOne_IsNotCollected() {
		GenericApplicationContext other = stage.context();
		other.registerBean("open", Tool.class, () -> new Tool("open", 0));
		other.refresh();

		part.attach(other, stage.start("tickets", other));

		assertEquals(List.of(), collected());
	}

	@Test
	void aDependentOfADependent_FillsOnlyTheCollectionsOfItsOwnDependencies() {
		attach("tickets", new Tool("open", 0));
		GenericApplicationContext reports = stage.context();
		reports.registerBean("report", Tool.class, () -> new Tool("report", 0));
		reports.refresh();

		part.attach(reports, stage.start("reports", reports, "tickets"));

		assertEquals(List.of("tickets:open"), collected());
	}

	// Starts a plugin depending on Assistant: its own tools, and what Chassis hands it of Assistant's.
	private AutoCloseable attach(String id, Tool... own) {
		GenericApplicationContext plugin = stage.context();
		stage.handDown(plugin, assistant, "tools");
		stage.handDown(plugin, assistant, "summary");
		for (Tool tool : own) plugin.registerBean(tool.name(), Tool.class, () -> tool);
		plugin.refresh();

		return part.attach(plugin, stage.start(id, plugin, "assistant"));
	}

	// What the collection holds, as <plugin>:<tool>.
	private List<String> collected() {
		return tools.all().stream().map(collected -> collected.getPlugin() + ":" + collected.getBean().name()).toList();
	}

	/**
	 * A tool a plugin offers Assistant.
	 *
	 * @param name  its name
	 * @param order its place among its plugin's tools
	 */
	private record Tool(@NotNull String name, int order) implements Ordered {
		@Override
		public int getOrder() {
			return order;
		}
	}
}
