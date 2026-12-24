package me.whereareiam.yui.common.plugin.part;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.Version;
import me.whereareiam.yui.api.event.Cancellable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.event.EventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Runs {@link EventsPart} on a real context of Yui and two plugin contexts beneath it.
 */
class EventsPartTest {
	private AnnotationConfigApplicationContext yui;
	private AnnotationConfigApplicationContext first;
	private AnnotationConfigApplicationContext second;
	private AutoCloseable firstForwarding;

	@BeforeEach
	void setUp() {
		yui = new AnnotationConfigApplicationContext();
		yui.refresh();
		first = plugin();
		second = plugin();

		EventsPart part = new EventsPart(yui);
		firstForwarding = part.attach(first, extension("first"));
		part.attach(second, extension("second"));
	}

	@AfterEach
	void tearDown() {
		second.close();
		first.close();
		yui.close();
	}

	@Test
	void anEventOfYui_ReachesEveryPlugin() {
		yui.publishEvent("joined");

		assertEquals(List.of("joined"), heard(first));
		assertEquals(List.of("joined"), heard(second));
	}

	@Test
	void anEventOfAPlugin_ReachesItOnceAndTheOthers() {
		first.publishEvent("verified");

		assertEquals(List.of("verified"), heard(first));
		assertEquals(List.of("verified"), heard(second));
	}

	@Test
	void aDetachedPlugin_HearsNoMore() throws Exception {
		firstForwarding.close();

		yui.publishEvent("joined");

		assertEquals(List.of(), heard(first));
	}

	@Test
	void aFailingPlugin_HoldsUpNeitherYuiNorTheOthers() {
		first.getBean(Listener.class).failing = true;

		yui.publishEvent("closed");
		yui.publishEvent("joined");

		assertEquals(List.of("closed", "joined"), heard(second));
	}

	@Test
	void aPluginFailingOnAnEventItMayStop_FailsWhoeverPublishedIt() {
		first.getBean(Listener.class).failing = true;

		assertThrows(IllegalStateException.class, () -> yui.publishEvent(new Leaving()));
	}

	private static ExtensionContext extension(String id) {
		ExtensionContext extension = mock(ExtensionContext.class);
		when(extension.descriptor()).thenReturn(ExtensionDescriptor.builder()
				.id(id)
				.name(id)
				.version(Version.of(1, 0, 0))
				.main(Listener.class.getName())
				.authors(List.of())
				.requires(Map.of())
				.build());

		return extension;
	}

	private AnnotationConfigApplicationContext plugin() {
		AnnotationConfigApplicationContext plugin = new AnnotationConfigApplicationContext();
		plugin.setParent(yui);
		plugin.register(Listener.class);
		plugin.refresh();

		return plugin;
	}

	private static List<String> heard(AnnotationConfigApplicationContext plugin) {
		return plugin.getBean(Listener.class).heard;
	}

	static class Listener {
		final List<String> heard = new ArrayList<>();
		boolean failing;

		@EventListener
		void on(String event) {
			failIfAsked();
			heard.add(event);
		}

		@EventListener
		void on(Leaving event) {
			failIfAsked();
		}

		private void failIfAsked() {
			if (failing) throw new IllegalStateException("A listener failed");
		}
	}

	@Getter
	@Setter
	static class Leaving implements Cancellable {
		private boolean cancelled;
	}
}
