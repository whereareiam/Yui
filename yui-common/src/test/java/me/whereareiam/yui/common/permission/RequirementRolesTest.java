package me.whereareiam.yui.common.permission;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.role.model.config.DeclaredRole;
import me.whereareiam.yui.api.role.model.config.Roles;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.permission.member.LanguageCondition;
import me.whereareiam.yui.common.permission.member.PermissionCondition;
import me.whereareiam.yui.common.permission.member.RoleCondition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.io.IOException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The roles that stand for a {@code requires:} list: the role a condition names, or the declared roles
 * given for its values, found in Atlas.
 */
class RequirementRolesTest {
	private static final MappedAtlas ATLAS = MappedAtlas.empty().with("staff", DiscordKind.ROLE, 10L, 11L)
			.with("russian", DiscordKind.ROLE, 30L).with("german", DiscordKind.ROLE, 31L)
			.with("nordic", DiscordKind.ROLE, 32L).with("danish", DiscordKind.ROLE, 33L);

	private Configura configura;
	private RequirementRoles roles;

	@BeforeEach
	void setUp() throws IOException {
		configura = ConfiguraConfiguration.build(ConfigurationType.YAML, () -> ATLAS);
		PermissionConfiguration configuration = new PermissionConfiguration();
		Conditions conditions = configuration.conditions(configura, Clock.systemUTC(),
				List.of(new PermissionCondition(), new RoleCondition(ATLAS), new LanguageCondition()));
		Map<String, DeclaredRole> declared = new LinkedHashMap<>();
		declared.put("russian", given("- language: ru"));
		declared.put("german", given("- language: de"));
		declared.put("nordic", given("- language: [sv-SE, da]"));
		declared.put("danish", given("- language: da"));
		declared.put("french-staff", given("- language: fr\n- role: staff"));
		declared.put("decoration", new DeclaredRole());
		StaticListableBeanFactory beans = new StaticListableBeanFactory(Map.of("roles", new Roles(declared)));
		roles = new RequirementRoles(conditions, configuration.conditionSettings(configura), ATLAS, beans.getBeanProvider(Roles.class));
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
	void aRoleOfSeveralValues_StandsForThemTogether() throws IOException {
		assertEquals(Optional.of(Set.of(30L, 32L)), roles.of(requires("- language: [ru, da, sv-SE]")));
		assertEquals(Optional.of(Set.of(33L)), roles.of(requires("- language: da")));
		assertEquals(Optional.empty(), roles.of(requires("- language: sv-SE")));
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

	private DeclaredRole given(String when) throws IOException {
		DeclaredRole role = new DeclaredRole();
		role.setWhen(requires(when));

		return role;
	}
}
