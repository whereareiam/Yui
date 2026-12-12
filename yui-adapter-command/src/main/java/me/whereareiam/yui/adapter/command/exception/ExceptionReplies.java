package me.whereareiam.yui.adapter.command.exception;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.interaction.command.GenericCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionHook;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.requests.restaction.WebhookMessageCreateAction;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
import org.incendo.cloud.discord.jda6.ReplySetting;
import org.incendo.cloud.discord.slash.DiscordSetting;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Sends the answer to a failed command to the member who used it.
 * <p>
 * Discord drops an interaction that is not answered within three seconds, so an answer defers the reply first
 * wherever it can, and is sent through the interaction's hook once it is made; without an interaction to defer it is
 * a reply of its own.
 */
@Component
@RequiredArgsConstructor
public final class ExceptionReplies {
	private final @NotNull JDA6CommandManager<Interaction> commandManager;

	/**
	 * Whether answers to failed commands are seen by the member alone.
	 */
	boolean ephemeralErrors() {
		return commandManager.discordSettings().get(DiscordSetting.EPHEMERAL_ERROR_MESSAGES);
	}

	/**
	 * Defers the reply where the interaction allows it and makes the answer once it is deferred; otherwise sends it as
	 * {@link #send} does.
	 */
	void reply(@NotNull CommandContext<Interaction> context, @NotNull Supplier<ExceptionResponse> response) {
		Interaction interaction = context.sender();
		boolean ephemeralErrors = ephemeralErrors();
		IReplyCallback replyCallback = interaction.getReplyCallback();
		GenericCommandInteractionEvent interactionEvent = interaction.getInteractionEvent();

		if (replyCallback != null && interactionEvent != null) {
			replyCallback.deferReply(ephemeralErrors).queue(_ -> throughHook(interactionEvent.getHook(), response.get()).queue());
			return;
		}

		send(context, response.get());
	}

	/**
	 * Sends an answer to an interaction whose reply was deferred already.
	 */
	void sendDeferred(@NotNull CommandContext<Interaction> context, @NotNull ExceptionResponse response, boolean ephemeralErrors) {
		GenericCommandInteractionEvent interactionEvent = context.sender().getInteractionEvent();
		if (interactionEvent == null) {
			send(context, response);
			return;
		}

		throughHook(interactionEvent.getHook(), response)
				.setEphemeral(ephemeralErrors)
				.queue();
	}

	/**
	 * Sends an answer: through the hook when the command deferred its reply, after deferring when the interaction
	 * allows it, and as a direct reply otherwise.
	 */
	void send(@NotNull CommandContext<Interaction> context, @NotNull ExceptionResponse response) {
		Interaction interaction = context.sender();
		ReplySetting<?> replySetting = context.getOrDefault(JDA6CommandManager.META_REPLY_SETTING, null);
		boolean ephemeralErrors = ephemeralErrors();
		IReplyCallback replyCallback = interaction.getReplyCallback();
		GenericCommandInteractionEvent interactionEvent = interaction.getInteractionEvent();

		if (replySetting != null && replySetting.defer()) {
			if (interactionEvent != null) throughHook(interactionEvent.getHook(), response).setEphemeral(ephemeralErrors).queue();

			return;
		}

		if (replyCallback != null && interactionEvent != null) {
			replyCallback.deferReply(ephemeralErrors).queue(_ -> throughHook(interactionEvent.getHook(), response).queue());
			return;
		}

		IReplyCallback direct = replyCallback != null ? replyCallback : interactionEvent;
		if (direct != null) asReply(direct, response).setEphemeral(ephemeralErrors).queue();
	}

	private static WebhookMessageCreateAction<Message> throughHook(InteractionHook hook, ExceptionResponse response) {
		return switch (response) {
			case ExceptionResponse.MessageResponse message -> hook.sendMessage(message.getMessage());
			case ExceptionResponse.EmbedResponse embed -> hook.sendMessageEmbeds(embed.getEmbedBuilder().build());
		};
	}

	private static ReplyCallbackAction asReply(IReplyCallback callback, ExceptionResponse response) {
		return switch (response) {
			case ExceptionResponse.MessageResponse message -> callback.reply(message.getMessage());
			case ExceptionResponse.EmbedResponse embed -> callback.replyEmbeds(embed.getEmbedBuilder().build());
		};
	}
}
