package me.whereareiam.yui.common.fact;

import me.whereareiam.yui.api.fact.FactSource;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Yui's sources and the running plugins', found by their fact, and asked so that one failing leaves the others.
 */
class FactSourcesTest {
	private final Source languages = new Source("language", false);
	private final FactSources sources = new FactSources(List.of(languages));

	@Test
	void aPluginsSources_AreFoundWhileItRuns() {
		Source verified = new Source("onboarding:verified", false);

		sources.add(List.of(verified));
		assertEquals(List.of(languages, verified), sources.all());
		assertEquals(Optional.of(verified), sources.find("onboarding:verified"));

		sources.remove(List.of(verified));
		assertEquals(Optional.empty(), sources.find("onboarding:verified"));
	}

	@Test
	void aSecondSourceOfOneFact_IsRefused() {
		assertThrows(IllegalStateException.class, () -> sources.add(List.of(new Source("language", false))));
	}

	@Test
	void aFailingSource_ForgetsNothing() {
		Source broken = new Source("interests:picked", true);

		assertFalse(sources.forget(broken, 1L));
		assertTrue(sources.forget(languages, 1L));
	}

	/** A source, or one that fails. */
	private record Source(String fact, boolean failing) implements FactSource {
		@Override
		public void forget(long member) {
			if (failing) throw new IllegalStateException("broken");
		}
	}
}
