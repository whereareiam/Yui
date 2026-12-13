package me.whereareiam.yui.common.conversation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.conversation.ConversationVoiceJoinedEvent;
import me.whereareiam.yui.api.event.conversation.ConversationVoiceLeftEvent;
import me.whereareiam.yui.common.conversation.closing.ConversationClosing;
import me.whereareiam.yui.common.conversation.held.OpenVoice;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.events.channel.ChannelDeleteEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceUpdateEvent;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * What happens to open conversations outside Yui: a message or a click on one of its components starts the idle time
 * again and calls off a close that waits, a deleted channel ends its conversation, and a member who leaves the server
 * leaves theirs, which closes once nobody it is for is left. A member, not a bot, who joins or leaves a voice
 * conversation's channel is published as present or gone, in the order they came, which takes nobody's part; once its channel stands empty,
 * its empty wait starts, and anyone joining calls it off.
 */
@Component
@RequiredArgsConstructor
public class ConversationActivity extends ListenerAdapter {
	private final @NotNull ConversationLedger ledger;
	private final @NotNull ConversationClosing closing;
	private final @NotNull ConversationUpkeep upkeep;
	private final @NotNull ApplicationEventPublisher events;

	@Override
	public void onMessageReceived(@NotNull MessageReceivedEvent event) {
		if (event.getAuthor().getIdLong() == event.getJDA().getSelfUser().getIdLong()) return;

		ledger.byChannel(event.getChannel().getIdLong()).ifPresent(closing::touched);
	}

	@Override
	public void onGenericComponentInteractionCreate(@NotNull GenericComponentInteractionCreateEvent event) {
		ledger.byChannel(event.getChannelIdLong()).ifPresent(closing::touched);
	}

	@Override
	public void onChannelDelete(@NotNull ChannelDeleteEvent event) {
		ledger.byChannel(event.getChannel().getIdLong()).ifPresent(closing::lost);
	}

	@Override
	public void onGuildMemberRemove(@NotNull GuildMemberRemoveEvent event) {
		long user = event.getUser().getIdLong();
		ledger.with(user).forEach(conversation -> upkeep.left(conversation, user));
	}

	@Override
	public void onGuildVoiceUpdate(@NotNull GuildVoiceUpdateEvent event) {
		if (event.getMember().getUser().isBot()) return;

		long member = event.getMember().getIdLong();
		voice(event.getChannelLeft()).ifPresent(conversation -> {
			conversation.departed(member);
			if (conversation.getPresent().isEmpty()) closing.emptied(conversation);
			events.publishEvent(new ConversationVoiceLeftEvent(conversation, member));
		});
		voice(event.getChannelJoined()).ifPresent(conversation -> {
			conversation.arrived(member);
			closing.filled(conversation);
			events.publishEvent(new ConversationVoiceJoinedEvent(conversation, member));
		});
	}

	private Optional<OpenVoice> voice(@Nullable AudioChannel channel) {
		if (channel == null) return Optional.empty();

		return ledger.byChannel(channel.getIdLong())
				.flatMap(open -> open instanceof OpenVoice voice ? Optional.of(voice) : Optional.empty());
	}
}
