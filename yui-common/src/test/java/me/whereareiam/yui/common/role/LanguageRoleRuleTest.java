package me.whereareiam.yui.common.role;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.event.fluctlight.FluctlightClearedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightAdditionalLanguageAddedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightAdditionalLanguageRemovedEvent;
import me.whereareiam.yui.api.event.fluctlight.language.FluctlightLanguageChangedEvent;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.languages.Language;
import me.whereareiam.yui.api.model.config.languages.Languages;
import me.whereareiam.yui.api.service.HeldFactRoles;
import me.whereareiam.yui.api.service.HeldFactRoles.Held;
import me.whereareiam.yui.common.config.provider.LanguagesProvider;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LanguageRoleRuleTest {
	private static final long USER = 123L;

	private HeldFactRoles roles;
	private User user;
	private LanguageRoleRule rule;

	@BeforeEach
	void setUp() {
		roles = new HeldFactRoles();
		Languages languages = new Languages(Map.of(
				DiscordLocale.GERMAN, language("100"),
				DiscordLocale.ENGLISH_US, language("200")
		));

		user = mock(User.class);
		when(user.getIdLong()).thenReturn(USER);
		rule = new LanguageRoleRule(roles, new LanguagesProvider() {
			@Override
			protected Languages load() {
				return languages;
			}
		}, MappedAtlas.empty());
	}

	@Test
	void languageChanged_TakesThePreviousRoleAndGivesTheNew() {
		Fluctlight german = fluctlight(DiscordLocale.GERMAN, Set.of());

		rule.onLanguageChanged(new FluctlightLanguageChangedEvent(german, DiscordLocale.ENGLISH_US));

		assertEquals(List.of(
				new Held(USER, "200", false, "language en-US"),
				new Held(USER, "100", true, "language de")
		), roles.holds());
	}

	@Test
	void languageChanged_KeepsThePreviousRoleWhenItIsStillSpoken() {
		Fluctlight german = fluctlight(DiscordLocale.GERMAN, Set.of(DiscordLocale.ENGLISH_US));

		rule.onLanguageChanged(new FluctlightLanguageChangedEvent(german, DiscordLocale.ENGLISH_US));

		assertEquals(new Held(USER, "200", true, "language en-US"), roles.holds().getFirst());
	}

	@Test
	void additionalLanguageAdded_GivesItsRole() {
		Fluctlight english = fluctlight(DiscordLocale.ENGLISH_US, Set.of(DiscordLocale.GERMAN));

		rule.onAdditionalLanguageAdded(new FluctlightAdditionalLanguageAddedEvent(english, DiscordLocale.GERMAN));

		assertEquals(List.of(new Held(USER, "100", true, "language de")), roles.holds());
	}

	@Test
	void additionalLanguageRemoved_TakesItsRole() {
		Fluctlight english = fluctlight(DiscordLocale.ENGLISH_US, Set.of());

		rule.onAdditionalLanguageRemoved(new FluctlightAdditionalLanguageRemovedEvent(english, DiscordLocale.GERMAN));

		assertEquals(List.of(new Held(USER, "100", false, "language de")), roles.holds());
	}

	@Test
	void languageWithoutRole_ChangesNoRole() {
		Fluctlight english = fluctlight(DiscordLocale.ENGLISH_US, Set.of(DiscordLocale.FRENCH));

		rule.onAdditionalLanguageAdded(new FluctlightAdditionalLanguageAddedEvent(english, DiscordLocale.FRENCH));

		assertEquals(List.of(), roles.holds());
	}

	@Test
	void cleared_TakesTheRolesOfLanguagesNoLongerSpoken() {
		Fluctlight before = fluctlight(DiscordLocale.GERMAN, Set.of());
		Fluctlight after = fluctlight(DiscordLocale.ENGLISH_US, Set.of());

		rule.onCleared(new FluctlightClearedEvent(before, after));

		assertEquals(Set.of(
				new Held(USER, "100", false, "language de"),
				new Held(USER, "200", true, "language en-US")
		), Set.copyOf(roles.holds()));
	}

	private Fluctlight fluctlight(DiscordLocale primary, Set<DiscordLocale> additional) {
		return Fluctlight.builder().user(user).primaryLanguage(primary).additionalLanguages(additional).build();
	}

	private static Language language(String role) {
		Language language = new Language();
		language.setRole(RoleRef.of(role));

		return language;
	}
}
