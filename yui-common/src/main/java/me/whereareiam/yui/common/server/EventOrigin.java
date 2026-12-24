package me.whereareiam.yui.common.server;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.events.GenericEvent;
import net.dv8tion.jda.api.events.automod.AutoModExecutionEvent;
import net.dv8tion.jda.api.events.automod.GenericAutoModRuleEvent;
import net.dv8tion.jda.api.events.channel.GenericChannelEvent;
import net.dv8tion.jda.api.events.channel.forum.GenericForumTagEvent;
import net.dv8tion.jda.api.events.emoji.GenericEmojiEvent;
import net.dv8tion.jda.api.events.guild.GenericGuildEvent;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.events.message.GenericMessageEvent;
import net.dv8tion.jda.api.events.message.MessageBulkDeleteEvent;
import net.dv8tion.jda.api.events.role.GenericRoleEvent;
import net.dv8tion.jda.api.events.soundboard.GenericSoundboardSoundEvent;
import net.dv8tion.jda.api.events.sticker.GenericGuildStickerEvent;
import net.dv8tion.jda.api.events.thread.GenericThreadEvent;
import net.dv8tion.jda.api.events.user.UserTypingEvent;
import net.dv8tion.jda.api.events.user.update.GenericUserPresenceEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Where an event of Discord happened. JDA gives each family of events its server in its own way, and has no common
 * type for it.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class EventOrigin {
	/**
	 * @param event an event
	 * @return the server it happened in, or {@code null} for a direct message and for what belongs to no server, such as
	 * the connection itself
	 */
	static @Nullable Guild guild(@NotNull GenericEvent event) {
		return switch (event) {
			case GenericGuildEvent guild -> guild.getGuild();
			case GenericMessageEvent message -> message.isFromGuild() ? message.getGuild() : null;
			case GenericInteractionCreateEvent interaction -> interaction.getGuild();
			case GenericChannelEvent channel -> channel.isFromGuild() ? channel.getGuild() : null;
			case MessageBulkDeleteEvent messages -> messages.getGuild();
			case GenericRoleEvent role -> role.getGuild();
			case GenericUserPresenceEvent presence -> presence.getGuild();
			case UserTypingEvent typing -> typing.getGuild();
			case GenericThreadEvent thread -> thread.getGuild();
			case GenericForumTagEvent tag -> tag.getChannel().getGuild();
			case GenericEmojiEvent emoji -> emoji.getGuild();
			case GenericGuildStickerEvent sticker -> sticker.getGuild();
			case GenericSoundboardSoundEvent sound -> sound.getGuild();
			case AutoModExecutionEvent moderation -> moderation.getGuild();
			case GenericAutoModRuleEvent rule -> rule.getRule().getGuild();
			default -> null;
		};
	}

	/**
	 * @param event an event that happened in no server
	 * @return the id of the direct message it happened in, or {@code null} when it happened in none
	 */
	static @Nullable Long directMessage(@NotNull GenericEvent event) {
		return switch (event) {
			case GenericMessageEvent message -> message.getChannel().getIdLong();
			case GenericInteractionCreateEvent interaction -> interaction.getChannelIdLong();
			case UserTypingEvent typing -> typing.getChannel().getIdLong();
			case GenericChannelEvent channel when channel.isFromType(ChannelType.PRIVATE) -> channel.getChannel().getIdLong();
			default -> null;
		};
	}

	/**
	 * @param event an event that happened in a direct message
	 * @return the id of the message whose button or menu was used, also to open the form that was sent, or {@code null}
	 * for any other event
	 */
	static @Nullable Long usedUnder(@NotNull GenericEvent event) {
		return switch (event) {
			case GenericComponentInteractionCreateEvent component -> component.getMessageIdLong();
			case ModalInteractionEvent form when form.getMessage() != null -> form.getMessage().getIdLong();
			default -> null;
		};
	}
}
