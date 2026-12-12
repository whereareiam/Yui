package me.whereareiam.yui.common.plugin;

import me.whereareiam.yui.api.plugin.PluginAttachment;
import me.whereareiam.yui.api.plugin.collection.CollectedBean;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.Ordered;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Runs {@link CollectionsPart} on plugins made by Chassis: Assistant declares a collection of tools and exports a tool
 * of its own, which Chassis hands down into the context of each plugin depending on it; Tickets and Faq depend on
 * Assistant and bring tools of their own.
 */
class CollectionsPartTest {
	private static final PluginStage.Plugin ASSISTANT =
			new PluginStage.Plugin("assistant", Assistant.class, List.of("me.whereareiam.yui.common.plugin"), List.of());
	private static final PluginStage.Plugin TICKETS = new PluginStage.Plugin("tickets", Tickets.class, List.of(), List.of("assistant"));
	private static final PluginStage.Plugin FAQ = new PluginStage.Plugin("faq", Faq.class, List.of(), List.of("assistant"));

	@TempDir
	Path folder;

	private PluginStage stage;
	private PluginCollection<?> tools;

	@BeforeEach
	void setUp() {
		stage = new PluginStage(new CollectionsPart(), folder);
		tools = stage.start(ASSISTANT).getBean(PluginCollection.class);
	}

	@AfterEach
	void tearDown() throws Exception {
		stage.close();
	}

	@Test
	void aDependentsOwnTools_AreCollectedInItsOrder() {
		stage.start(TICKETS);

		assertEquals(List.of(collected("tickets", "open", 1), collected("tickets", "close", 2)), tools.all());
	}

	@Test
	void dependents_AreCollectedInTheOrderTheyStarted() {
		stage.start(TICKETS);
		stage.start(FAQ);

		assertEquals(
				List.of(collected("tickets", "open", 1), collected("tickets", "close", 2), collected("faq", "answer", 0)),
				tools.all()
		);
	}

	@Test
	void aStoppedDependent_LeavesTheCollection() throws Exception {
		stage.start(TICKETS);
		stage.start(FAQ);

		stage.stop("tickets");

		assertEquals(List.of(collected("faq", "answer", 0)), tools.all());
	}

	@Test
	void aRestartedDependent_ComesAfterThoseStillRunning() throws Exception {
		stage.start(TICKETS);
		stage.start(FAQ);

		stage.stop("tickets");
		stage.start(TICKETS);

		assertEquals(
				List.of(collected("faq", "answer", 0), collected("tickets", "open", 1), collected("tickets", "close", 2)),
				tools.all()
		);
	}

	@Test
	void aPluginNotDependingOnTheDeclaringOne_IsNotCollected() {
		stage.start(new PluginStage.Plugin("reports", Reports.class, List.of(), List.of()));

		assertEquals(List.of(), tools.all());
	}

	@Test
	void aDependentOfADependent_FillsOnlyTheCollectionsOfItsOwnDependencies() {
		stage.start(TICKETS);
		stage.start(new PluginStage.Plugin("reports", Reports.class, List.of(), List.of("tickets")));

		assertEquals(List.of(collected("tickets", "open", 1), collected("tickets", "close", 2)), tools.all());
	}

	private static CollectedBean<Tool> collected(String plugin, String name, int order) {
		return new CollectedBean<>(plugin, new Tool(name, order));
	}

	/**
	 * A tool a plugin offers Assistant.
	 *
	 * @param name  its name
	 * @param order its place among its plugin's tools
	 */
	record Tool(@NotNull String name, int order) implements Ordered {
		@Override
		public int getOrder() {
			return order;
		}
	}

	@Configuration(proxyBeanMethods = false)
	@Import(PluginAttachment.class)
	static class Assistant {
		@Bean
		PluginCollection<Tool> tools() {
			return new PluginCollection<>(Tool.class);
		}

		@Bean
		Tool summary() {
			return new Tool("summary", 0);
		}
	}

	@Configuration(proxyBeanMethods = false)
	@Import(PluginAttachment.class)
	static class Tickets {
		@Bean
		Tool close() {
			return new Tool("close", 2);
		}

		@Bean
		Tool open() {
			return new Tool("open", 1);
		}
	}

	@Configuration(proxyBeanMethods = false)
	@Import(PluginAttachment.class)
	static class Faq {
		@Bean
		Tool answer() {
			return new Tool("answer", 0);
		}
	}

	@Configuration(proxyBeanMethods = false)
	@Import(PluginAttachment.class)
	static class Reports {
		@Bean
		Tool report() {
			return new Tool("report", 0);
		}
	}
}
