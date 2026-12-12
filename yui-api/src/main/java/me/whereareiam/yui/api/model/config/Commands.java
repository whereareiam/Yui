package me.whereareiam.yui.api.model.config;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * The shape of a {@code commands.yml}, Yui's or a plugin's: each command's definition under its id. Yui fills it with
 * the defaults of the context's {@link me.whereareiam.yui.api.command.CommandDefaults} and reads the server owner's
 * file over them.
 */
@Getter
@Setter
public class Commands {
	private @NotNull Map<String, CommandDefinition> commands = new HashMap<>();
}
