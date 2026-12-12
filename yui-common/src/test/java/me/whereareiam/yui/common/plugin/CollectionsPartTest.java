package me.whereareiam.yui.common.plugin;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.Ordered;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Runs {@link CollectionsPart} on plugin contexts as Chassis makes them: Assistant declares a collection of tools and
 * offers a tool of its own, which Chassis hands down, with the collection, into the context of each plugin depending
 * on it; Tickets and Faq depend on Assistant and bring tools of their own.
 */
class CollectionsPartTest {
	private final CollectionsPart part = new CollectionsPart();
	private final List<GenericApplicationContext> contexts = new ArrayList<>();
	private PluginCollection<Tool> tools;
	private GenericApplicationContext assistant;

	@BeforeEach
	void setUp() {
		tools = new PluginCollection<>(Tool.class);
		assistant = context();
		assistant.registerBean("tools", PluginCollection.class, () -> tools);
		assistant.registerBean("summary", Tool.class, () -> new Tool("summary", 0));
		assistant.refresh();
		part.attach(assistant, extension("assistant"));
	}

	@AfterEach
	void tearDown() {
		contexts.forEach(GenericApplicationContext::close);
	}

	@Test
	void aDependentsTools_AreCollectedInItsOrder() {
		part.attach(dependent(new Tool("close", 2), new Tool("open", 1)), extension("tickets", "assistant"));

		assertEquals(List.of("tickets:open", "tickets:close"), collected());
	}

	@Test
	void dependents_AreCollectedInTheOrderTheyStarted() {
		part.attach(dependent(new Tool("open", 0)), extension("tickets", "assistant"));
		part.attach(dependent(new Tool("answer", 0)), extension("faq", "assistant"));

		assertEquals(List.of("tickets:open", "faq:answer"), collected());
	}

	@Test
	void aStoppedDependent_LeavesTheCollection() throws Exception {
		AutoCloseable tickets = part.attach(dependent(new Tool("open", 0)), extension("tickets", "assistant"));
		part.attach(dependent(new Tool("answer", 0)), extension("faq", "assistant"));

		tickets.close();

		assertEquals(List.of("faq:answer"), collected());
	}

	@Test
	void aRestartedDependent_ComesAfterThoseStillRunning() throws Exception {
		AutoCloseable tickets = part.attach(dependent(new Tool("open", 0)), extension("tickets", "assistant"));
		part.attach(dependent(new Tool("answer", 0)), extension("faq", "assistant"));

		tickets.close();
		part.attach(dependent(new Tool("open", 0)), extension("tickets", "assistant"));

		assertEquals(List.of("faq:answer", "tickets:open"), collected());
	}

	@Test
	void aPluginNotDependingOnTheDeclaringOne_IsNotCollected() {
		GenericApplicationContext other = context();
		other.registerBean("open", Tool.class, () -> new Tool("open", 0));
		other.refresh();

		part.attach(other, extension("tickets"));

		assertEquals(List.of(), collected());
	}

	@Test
	void aDependentOfADependent_FillsOnlyTheCollectionsOfItsOwnDependencies() {
		GenericApplicationContext tickets = dependent(new Tool("open", 0));
		part.attach(tickets, extension("tickets", "assistant"));
		GenericApplicationContext reports = context();
		reports.registerBean("report", Tool.class, () -> new Tool("report", 0));
		reports.refresh();

		part.attach(reports, extension("reports", "tickets"));

		assertEquals(List.of("tickets:open"), collected());
	}

	// A plugin depending on Assistant: its own tools, and what Chassis hands it of Assistant's.
	private GenericApplicationContext dependent(Tool... own) {
		GenericApplicationContext plugin = context();
		plugin.getBeanFactory().registerSingleton("chassis.assistant.tools", tools);
		plugin.getBeanFactory().registerSingleton("chassis.assistant.summary", assistant.getBean("summary"));
		for (Tool tool : own) plugin.registerBean(tool.name(), Tool.class, () -> tool);
		plugin.refresh();

		return plugin;
	}

	private GenericApplicationContext context() {
		GenericApplicationContext context = new GenericApplicationContext();
		contexts.add(context);

		return context;
	}

	private static ExtensionContext extension(String id, String... dependencies) {
		ExtensionDescriptor descriptor = mock(ExtensionDescriptor.class);
		when(descriptor.getId()).thenReturn(id);
		List<ExtensionDescriptor.Dependency> needed = new ArrayList<>();
		for (String dependency : dependencies) needed.add(ExtensionDescriptor.Dependency.builder().id(dependency).build());
		when(descriptor.getDependencies()).thenReturn(needed);

		ExtensionContext extension = mock(ExtensionContext.class);
		when(extension.descriptor()).thenReturn(descriptor);

		return extension;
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
