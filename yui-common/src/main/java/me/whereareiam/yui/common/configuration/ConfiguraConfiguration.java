package me.whereareiam.yui.common.configuration;

import me.whereareiam.conditia.adapter.configura.ConditiaFeature;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.config.ConfigurationTypeResolver;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.jackson.ConfigModule;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.function.Supplier;

/**
 * The Configura instance Yui reads its configuration files with: YAML or JSON as the installation chooses, Yui's
 * own value types, Atlas references and Conditia's {@code requires:} lists.
 */
@Configuration
public class ConfiguraConfiguration {
	@Bean
	public Configura configura(ConfigurationTypeResolver resolver, ObjectProvider<Atlas> atlas) {
		return build(resolver.getConfigurationType(), atlas::getObject);
	}

	/**
	 * Builds the instance for files in the given format.
	 *
	 * @param type  YAML or JSON
	 * @param atlas the Atlas the names of files are checked against, asked only when a file names something; Yui's reads
	 *              the files of {@code atlas/} with this very instance
	 * @return a new instance
	 */
	public static @NotNull Configura build(@NotNull ConfigurationType type, @NotNull Supplier<Atlas> atlas) {
		return Configura.builder()
				.format(type == ConfigurationType.JSON ? Format.JSON : Format.YAML)
				.module(new ConfigModule(atlas))
				.feature(new ConditiaFeature())
				.build();
	}
}
