package me.whereareiam.yui.adapter.command.definition;

import lombok.Value;
import me.whereareiam.yui.api.command.DefinitionProvider;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import me.whereareiam.yui.api.type.Source;
import org.jetbrains.annotations.NotNull;

/**
 * A command's definition together with the {@link DefinitionProvider} it came from.
 * <p>
 * {@link DefinitionProviderRegistry} hands these out when it merges its providers, and {@link CommandDefinitionRegistry}
 * keeps them, so a command's texts are looked up under its provider's id and a provider's definitions can be removed
 * when it goes away.
 */
@Value
public class ProvidedDefinition {
	/**
	 * The id of the provider, which a command's texts lie under.
	 */
	@NotNull String providerId;

	/**
	 * Whether Yui or a plugin provided the definition.
	 */
	@NotNull Source source;

	@NotNull CommandDefinition definition;
}
