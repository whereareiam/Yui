package me.whereareiam.yui.common.config.provider.command;

import me.whereareiam.yui.api.command.CommandDefaults;
import me.whereareiam.yui.api.command.CommandTexts;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.type.Source;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

/**
 * Yui's own {@code commands.yml}, the settings of its commands (whether each is on, who may use it, its cooldown),
 * over the defaults of Yui's context: the {@code internal} source of command definitions, read the way a plugin's is.
 */
@Component
@DependsOn("atlasProvider")
public class YuiCommands extends CommandFile {
	public YuiCommands(
			@NotNull @Qualifier("dataPath") Path dataPath,
			@NotNull List<CommandDefaults> defaults,
			@NotNull ConfigReader reader
	) {
		super(CommandTexts.CORE, Source.INTERNAL, dataPath.resolve("commands"), defaults, reader);
	}
}
