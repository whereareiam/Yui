package me.whereareiam.yui.common.web;

import me.whereareiam.yui.api.plugin.PluginAttachment;
import me.whereareiam.yui.api.web.WebhookReceiver;
import me.whereareiam.yui.common.plugin.PluginStage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Serves a plugin's own webhook receivers while it runs.
 */
class WebhookReceiversPartTest {
	@TempDir
	Path folder;

	private final DefaultWebhookReceivers receivers = new DefaultWebhookReceivers();

	@Test
	void aPluginsReceivers_AreServedWhileItRuns() throws Exception {
		try (PluginStage plugins = new PluginStage(new WebhookReceiversPart(receivers), folder)) {
			plugins.start(new PluginStage.Plugin("feeds-github", GitHub.class, List.of(), List.of()));
			assertTrue(receivers.find("feeds-github").isPresent());

			plugins.stop("feeds-github");
			assertTrue(receivers.find("feeds-github").isEmpty());
		}
	}

	@Test
	void aPluginWithTwoReceiversAtOnePath_DoesNotStart_AndLeavesNoneBehind() throws Exception {
		try (PluginStage plugins = new PluginStage(new WebhookReceiversPart(receivers), folder)) {
			assertThrows(RuntimeException.class, () -> plugins.start(new PluginStage.Plugin("twice", Twice.class, List.of(), List.of())));
		}

		assertTrue(receivers.find("twice").isEmpty());
	}

	@Configuration(proxyBeanMethods = false)
	@Import(PluginAttachment.class)
	static class GitHub {
		@Bean
		WebhookReceiver receiver() {
			return request -> { };
		}
	}

	@Configuration(proxyBeanMethods = false)
	@Import(PluginAttachment.class)
	static class Twice {
		@Bean
		WebhookReceiver first() {
			return request -> { };
		}

		@Bean
		WebhookReceiver second() {
			return request -> { };
		}
	}
}
