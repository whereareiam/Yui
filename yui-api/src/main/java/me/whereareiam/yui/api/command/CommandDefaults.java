package me.whereareiam.yui.api.command;

import me.whereareiam.yui.api.command.model.CommandDefinition;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * The default definitions of commands, which the {@code commands.yml} of their owner may change: Yui's own file for
 * Yui's commands, {@code plugins/<id>/commands.yml} for a plugin's. Yui finds every bean of this type in a context,
 * reads the context's file over their defaults and reads it again on {@code /yui reload}; a plugin only declares them.
 *
 * <pre>{@code
 * @Component
 * @RequiredArgsConstructor
 * public class VerifyDefaults implements CommandDefaults {
 *     private final ConfigReader reader;
 *
 *     public Map<String, CommandDefinition> commands() {
 *         return Map.of("verify", CommandDefinition.builder()
 *                 .enabled(true)
 *                 .aliases(List.of("verify"))
 *                 .usage("{command} {alias} <user>")
 *                 .category(CommandCategory.ADMINISTRATION)
 *                 .requires(reader.parse("- audience: moderator", Requirements.class))
 *                 .build());
 *     }
 * }
 * }</pre>
 */
public interface CommandDefaults {
	/**
	 * @return each command's default definition under the id its {@code @Definition} names; two beans of one context
	 * that define the same id stop the context from starting
	 */
	@NotNull Map<String, CommandDefinition> commands();
}
