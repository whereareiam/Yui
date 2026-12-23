package me.whereareiam.yui.common.plugin.part;

import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.plugin.PluginAttachment;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.member.PermissionCondition;
import me.whereareiam.yui.common.plugin.PluginStage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class ConditionsPartTest {
	@TempDir
	Path folder;

	@Test
	void aPluginsAudiences_AreNamedUnderItsId() throws Exception {
		Files.writeString(folder.resolve("audiences.yml"), "staff:\n  - permission: MANAGE_ROLES\n");
		Configura configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
		Conditions conditions = new PermissionConfiguration().conditions(configura, Clock.systemUTC(), List.of(new PermissionCondition()));

		try (PluginStage plugins = new PluginStage(new ConditionsPart(conditions, new ConfiguraReader(configura)), folder)) {
			plugins.start(new PluginStage.Plugin("onboarding", Onboarding.class, List.of(), List.of()));
			Requirements requires = configura.mapper().readValue("- audience: onboarding:staff", Requirements.class);

			assertDoesNotThrow(
					() -> conditions.deferredPlace("test.requires", requires, PermissionParts.ACTOR, PermissionParts.LOCATION)
			);
		}
	}

	@Configuration(proxyBeanMethods = false)
	@Import(PluginAttachment.class)
	static class Onboarding {
	}
}
