package me.whereareiam.yui.common.message;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.DirectNotes;
import me.whereareiam.yui.installation.api.DirectMessages;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.concrete.PrivateChannel;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Yui's {@link DirectNotes}: a note with components is given to this server as it is sent, so their use comes back here.
 */
@Component
@RequiredArgsConstructor
public class DefaultDirectNotes implements DirectNotes {
	private final @NotNull JDA jda;
	private final @NotNull Server server;
	private final @NotNull DirectMessages directMessages;

	@Override
	public @NotNull CompletableFuture<Long> send(long person, @NotNull MessageCreateData note) {
		return channel(person).thenCompose(channel -> channel.sendMessage(note).submit()).thenApply(sent -> {
			if (!note.getComponents().isEmpty()) directMessages.giveNote(sent.getIdLong(), server);

			return sent.getIdLong();
		});
	}

	@Override
	public @NotNull CompletableFuture<Void> edit(long person, long note, @NotNull MessageEditData change) {
		return channel(person).thenCompose(channel -> channel.editMessageById(note, change).submit()).thenApply(ignored -> null);
	}

	private CompletableFuture<PrivateChannel> channel(long person) {
		return jda.openPrivateChannelById(person).submit();
	}
}
