package me.whereareiam.yui.common.fluctlight;

import me.whereareiam.yui.api.event.fluctlight.language.FluctlightAdditionalLanguageAddedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightLanguageChangedEvent;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.fact.RecordingFacts.Changed;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LanguageFactsTest {
	private static final long USER = 123L;

	private final RecordingFacts facts = new RecordingFacts();
	private final LanguageFacts languages = new LanguageFacts(facts);

	@Test
	void aChangedLanguage_IsAnnounced() {
		Fluctlight german = fluctlight(DiscordLocale.GERMAN, Set.of());

		languages.onLanguageChanged(new FluctlightLanguageChangedEvent(german, DiscordLocale.ENGLISH_US));
		languages.onAdditionalLanguageAdded(new FluctlightAdditionalLanguageAddedEvent(german, DiscordLocale.FRENCH));

		assertEquals(List.of(new Changed(USER, LanguageFacts.FACT), new Changed(USER, LanguageFacts.FACT)), facts.changes());
	}

	private static Fluctlight fluctlight(DiscordLocale primary, Set<DiscordLocale> additional) {
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(USER);

		return Fluctlight.builder().user(user).primaryLanguage(primary).additionalLanguages(additional).build();
	}
}
