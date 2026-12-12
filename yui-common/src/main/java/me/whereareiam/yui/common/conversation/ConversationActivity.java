package me.whereareiam.yui.common.conversation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.common.conversation.closing.ConversationClosing;
import net.dv8tion.jda.api.events.channel.ChannelDeleteEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * What happens to open conversations outside Yui: a message or a click on one of its components starts the idle time
 * again and calls off a close that waits, a deleted channel ends its conversation, and a member who leaves the server
 * leaves theirs, which closes once nobody it is for is left.
 */
@Component
@RequiredArgsConstructor
public class ConversationActivity extends ListenerAdapter {
	private final @NotNull ConversationLedger ledger;
	private final @NotNull ConversationClosing closing;
	private final @NotNull ConversationUpkeep upkeep;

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
}
