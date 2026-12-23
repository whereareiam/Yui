package me.whereareiam.yui.common.fact;

import me.whereareiam.yui.api.event.fluctlight.FluctlightClearedEvent;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.fact.RecordingFacts.Changed;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A cleared profile has every source forget the member and announces each fact.
 */
class FactClearingTest {
	private static final long MEMBER = 42L;

	private final List<String> forgotten = new ArrayList<>();
	private final RecordingFacts facts = new RecordingFacts();
	private final Source languages = new Source("language", false, forgotten);

	@Test
	void aClearedProfile_IsForgottenByEverySourceAndEachFactAnnounced() {
		clear(languages, new Source("interests:picked", false, forgotten));

		assertEquals(List.of("language", "interests:picked"), forgotten);
		assertEquals(List.of(new Changed(MEMBER, "language"), new Changed(MEMBER, "interests:picked")), facts.changes());
	}

	@Test
	void aSourceThatCannotForget_IsNotAnnounced() {
		clear(new Source("onboarding:verified", true, forgotten), languages);

		assertEquals(List.of(new Changed(MEMBER, "language")), facts.changes());
	}

	private void clear(FactSource... sources) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(MEMBER);
		Fluctlight fluctlight = Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build();

		new FactClearing(new FactSources(List.of(sources)), facts).onCleared(new FluctlightClearedEvent(fluctlight));
	}

	/** A source that notes whom it forgets, or fails to. */
	private record Source(String fact, boolean failing, List<String> forgotten) implements FactSource {
		@Override
		public void forget(long member) {
			if (failing) throw new IllegalStateException("broken");
			forgotten.add(fact);
		}
	}
}
