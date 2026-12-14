package me.whereareiam.yui.common.permission;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.model.config.languages.Language;
import me.whereareiam.yui.api.model.config.languages.Languages;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.config.ConfiguraConfiguration;
import me.whereareiam.yui.common.config.provider.LanguagesProvider;
import me.whereareiam.yui.common.permission.type.member.LanguageCondition;
import me.whereareiam.yui.common.permission.type.member.PermissionCondition;
import me.whereareiam.yui.common.permission.type.member.RoleCondition;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The roles that stand for a {@code requires:} list: those a single role-backed condition answers, found in Atlas.
 */
class RequirementRolesTest {
	private static final MappedAtlas ATLAS = MappedAtlas.empty().with("staff", DiscordKind.ROLE, 10L, 11L);

	private Configura configura;
	private RequirementRoles roles;

	@BeforeEach
	void setUp() {
		configura = ConfiguraConfiguration.build(ConfigurationType.YAML, () -> ATLAS);
		LanguagesProvider languages = new LanguagesProvider() {
			@Override
			protected Languages load() {
				return new Languages(Map.of(DiscordLocale.RUSSIAN, language("30"), DiscordLocale.GERMAN, language("31"),
						DiscordLocale.FRENCH, new Language()));
			}
		};
		PermissionConfiguration configuration = new PermissionConfiguration();
		Conditions conditions = configuration.conditions(configura, Clock.systemUTC(),
				List.of(new PermissionCondition(), new RoleCondition(ATLAS), new LanguageCondition(languages)));
		roles = new RequirementRoles(conditions, configuration.conditionSettings(configura), ATLAS);
	}

	@Test
	void aConditionListingValues_IsTheRoleOfEach() throws IOException {
		assertEquals(Optional.of(Set.of(30L, 31L)), roles.of(requires("- language: [ru, de]")));
	}

	@Test
	void aValueWithoutARole_LeavesTheConditionToMembers() throws IOException {
		assertEquals(Optional.empty(), roles.of(requires("- language: [ru, fr]")));
	}

	@Test
	void aRoleName_IsEveryRoleItStandsFor() throws IOException {
		assertEquals(Optional.of(Set.of(10L, 11L)), roles.of(requires("- role: staff")));
	}

	@Test
	void severalRolesAllHeld_HaveNoRoleToStandForThem() throws IOException {
		assertEquals(Optional.empty(), roles.of(requires("- role: [staff, 12]")));
	}

	@Test
	void aRoleAtlasDoesNotKnow_HasNoRoleToStandForIt() throws IOException {
		assertEquals(Optional.empty(), roles.of(requires("- role: helpers")));
	}

	@Test
	void twoConditions_AreLeftToMembers() throws IOException {
		assertEquals(Optional.empty(), roles.of(requires("- language: ru\n- role: staff")));
	}

	@Test
	void aConditionNoRoleStandsFor_IsLeftToMembers() throws IOException {
		assertEquals(Optional.empty(), roles.of(requires("- permission: MANAGE_SERVER")));
	}

	private Requirements requires(String yaml) throws IOException {
		return configura.mapper().readValue(yaml, Requirements.class);
	}

	private static Language language(String role) {
		Language language = new Language();
		language.setRole(RoleRef.of(role));
		return language;
	}
}
