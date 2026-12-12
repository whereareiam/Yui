package me.whereareiam.yui.api.command;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.interaction.command.GenericCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionHook;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Framework-agnostic interaction wrapper that uses Fluctlight instead of User.
 * <p>
 * This class mirrors the structure of Cloud's JDAInteraction but uses Fluctlight,
 * making our framework independent of Cloud while maintaining the same API structure.
 */
@Getter
@RequiredArgsConstructor
@SuppressWarnings("unused")
public class Interaction {
	/**
	 * The member who ran the command.
	 */
	private final @NotNull Fluctlight fluctlight;

	/**
	 * The guild the command was run in, or {@code null} outside a guild.
	 */
	private final @Nullable Guild guild;

	/**
	 * The interaction event that ran the command, or {@code null} where none applies.
	 */
	private final @Nullable GenericCommandInteractionEvent interactionEvent;

	/**
	 * The callback to reply with, or {@code null} where none applies.
	 */
	private final @Nullable IReplyCallback replyCallback;

	/**
	 * The raw JDA option mappings.
	 */
	private final @NotNull List<OptionMapping> optionMappings;

	/**
	 * Returns the option mapping with the given {@code key}, if it exists.
	 *
	 * @param key mapping key
	 * @return the mapping
	 */
	public @NotNull Optional<OptionMapping> getOptionMapping(final @NotNull String key) {
		Objects.requireNonNull(key, "key");
		return optionMappings.stream()
				.filter(mapping -> mapping.getName().equalsIgnoreCase(key))
				.findFirst();
	}

	/**
	 * Defers the reply for the interaction, typically used when processing may take time.
	 *
	 * @param ephemeral whether the deferred response should be ephemeral
	 * @return the reply callback action for further customization
	 */
	public @NotNull ReplyCallbackAction deferReply(final boolean ephemeral) {
		Objects.requireNonNull(replyCallback, "replyCallback");
		return replyCallback.deferReply(ephemeral);
	}

	/**
	 * Provides the {@link InteractionHook} to edit the original interaction reply.
	 *
	 * @return the interaction hook
	 */
	public @NotNull InteractionHook getHook() {
		Objects.requireNonNull(replyCallback, "replyCallback");
		return replyCallback.getHook();
	}
}

