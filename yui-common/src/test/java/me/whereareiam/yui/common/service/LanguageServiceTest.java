package me.whereareiam.yui.common.service;

import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.model.config.languages.Language;
import me.whereareiam.yui.api.model.config.languages.Languages;
import me.whereareiam.yui.api.persistence.core.fluctlight.LanguagePersistence;
import me.whereareiam.yui.common.config.provider.LanguagesProvider;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LanguageServiceTest {
	@Mock
	private LanguagesProvider languagesProvider;
	
	@Mock
	private LanguagePersistence languagePersistence;
	
	
	@Mock
	private ObjectProvider<Settings> settingsProvider;
	
	@Mock
	private Settings settings;
	
	private LanguageService languageService;
	
	@BeforeEach
	void setUp() {
		languageService = new LanguageService(
				languagesProvider, languagePersistence, settingsProvider
		);
		
		when(settingsProvider.getObject()).thenReturn(settings);
		when(settings.getLocale()).thenReturn(DiscordLocale.ENGLISH_US);
	}
	
	@Test
	void sync_AddsTheListedLanguages() {
		when(languagesProvider.get()).thenReturn(languages(DiscordLocale.ENGLISH_US, DiscordLocale.GERMAN));

		languageService.reload();

		verify(languagePersistence).addLanguage(DiscordLocale.ENGLISH_US);
		verify(languagePersistence).addLanguage(DiscordLocale.GERMAN);
	}

	@Test
	void offered_IsWhatThisServerListsAlone() {
		when(languagesProvider.get()).thenReturn(languages(DiscordLocale.ENGLISH_US));
		when(languagePersistence.languageExists(DiscordLocale.ENGLISH_US)).thenReturn(true);

		languageService.reload();

		verify(languagePersistence, never()).addLanguage(any());
		assertEquals(Set.of(DiscordLocale.ENGLISH_US), languageService.offered());
	}

	@Test
	void sync_OffersTheDefaultLocaleEvenWhenItIsNotListed() {
		when(languagesProvider.get()).thenReturn(languages(DiscordLocale.GERMAN));

		languageService.reload();

		verify(languagePersistence).addLanguage(DiscordLocale.GERMAN);
		verify(languagePersistence).addLanguage(DiscordLocale.ENGLISH_US);
	}

	private static Languages languages(DiscordLocale... locales) {
		Map<DiscordLocale, Language> languages = new LinkedHashMap<>();
		for (DiscordLocale locale : locales) languages.put(locale, new Language());

		return new Languages(languages);
	}
}
