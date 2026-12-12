package me.whereareiam.yui.common.fluctlight;

import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightAdditionalLanguageAddedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightLanguageChangedEvent;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.fact.RecordingFacts.Changed;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.languages.Language;
import me.whereareiam.yui.api.model.config.languages.Languages;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.common.config.provider.LanguagesProvider;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LanguageFactsTest {
	private static final long USER = 123L;
	private static final RoleRef GERMAN = RoleRef.of("100");
	private static final RoleRef ENGLISH = RoleRef.of("200");

	private final RecordingFacts facts = new RecordingFacts();
	private final InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
	private User user;
	private LanguageFacts languages;

	@BeforeEach
	void setUp() {
		Map<DiscordLocale, Language> configured = new LinkedHashMap<>();
		configured.put(DiscordLocale.GERMAN, language(GERMAN));
		configured.put(DiscordLocale.ENGLISH_US, language(ENGLISH));
		configured.put(DiscordLocale.FRENCH, new Language());

		user = mock(User.class);
		when(user.getIdLong()).thenReturn(USER);
		languages = new LanguageFacts(fluctlights, new LanguagesProvider() {
			@Override
			protected Languages load() {
				return new Languages(configured);
			}
		}, facts);
	}

	@Test
	void roles_HoldTheRoleOfEachSpokenLanguage() {
		fluctlights.put(fluctlight(DiscordLocale.GERMAN, Set.of(DiscordLocale.FRENCH)));

		assertEquals(List.of(
				new FactRole(GERMAN, true, "de"),
				new FactRole(ENGLISH, false, "en-US")
		), languages.roles(USER));
	}

	@Test
	void roles_OfAnUnknownUser_AreNone() {
		assertEquals(List.of(), languages.roles(USER));
	}

	@Test
	void aChangedLanguage_IsAnnounced() {
		Fluctlight german = fluctlight(DiscordLocale.GERMAN, Set.of());

		languages.onLanguageChanged(new FluctlightLanguageChangedEvent(german, DiscordLocale.ENGLISH_US));
		languages.onAdditionalLanguageAdded(new FluctlightAdditionalLanguageAddedEvent(german, DiscordLocale.FRENCH));

		assertEquals(List.of(new Changed(USER, LanguageFacts.FACT), new Changed(USER, LanguageFacts.FACT)), facts.changes());
	}

	private Fluctlight fluctlight(DiscordLocale primary, Set<DiscordLocale> additional) {
		return Fluctlight.builder().user(user).primaryLanguage(primary).additionalLanguages(additional).build();
	}

	private static Language language(RoleRef role) {
		Language language = new Language();
		language.setRole(role);

		return language;
	}
}
