package me.whereareiam.yui.common.permission;

import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import me.whereareiam.conditia.ConditionType;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.SettingsReader;
import me.whereareiam.conditia.adapter.configura.ConfiguraSettings;
import me.whereareiam.conditia.common.ConditionsOptions;
import me.whereareiam.conditia.common.DefaultConditions;
import me.whereareiam.configura.Configura;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

/**
 * Yui's {@link Conditions}: every {@code requires:} is bound and checked through it. Core's condition types are
 * registered here, settings read with Yui's value types and enums in any case ({@code channel-type: text}), named
 * lists are audiences ({@code audience: moderator}), and {@code time} and {@code date} read Yui's clock, in the server's
 * zone. Plugins register their types through their own scope. The
 * settings reader is a bean of its own, so what reads a condition's settings outside Conditia reads them alike.
 */
@Configuration
public class PermissionConfiguration {
	@Bean
	public Conditions conditions(Configura configura, Clock clock, List<ConditionType<?>> types) {
		Conditions conditions = new DefaultConditions(ConditionsOptions.builder()
				.reader(conditionSettings(configura))
				.clock(clock)
				.namedLists(Optional.of("audience"))
				.build());
		types.forEach(conditions::register);

		return conditions;
	}

	@Bean
	public SettingsReader conditionSettings(Configura configura) {
		return new ConfiguraSettings(settingsMapper(configura));
	}

	@SuppressWarnings("deprecation")
	private static ObjectMapper settingsMapper(Configura configura) {
		ObjectMapper mapper = configura.mapper().copy();
		mapper.configure(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS, true);

		return mapper;
	}
}
