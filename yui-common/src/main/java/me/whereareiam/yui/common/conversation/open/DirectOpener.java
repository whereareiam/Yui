package me.whereareiam.yui.common.conversation.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import me.whereareiam.yui.installation.api.DirectMessages;
import me.whereareiam.yui.installation.api.model.Server;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.concrete.PrivateChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Opens a direct message. It fails when the member does not accept direct messages from Yui, which only shows when
 * the first message is refused, so a direct conversation always starts with one. From then on
 * what the member writes there is this server's. Nobody can be added to it or taken out.
 */
@Component
@RequiredArgsConstructor
public class DirectOpener implements ConversationOpener {
	private final @NotNull JDA jda;
	private final @NotNull Server server;
	private final @NotNull DirectMessages directMessages;

	@Override
	public @NotNull ConversationType type() {
		return ConversationType.DIRECT;
	}

	@Override
	public @NotNull CompletableFuture<ConversationVenue> open(
			@NotNull String purpose,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationSetup setup
	) {
		long member = people.keySet().iterator().next();

		return jda.retrieveUserById(member).submit()
				.thenCompose(user -> user.openPrivateChannel().submit())
				.thenCompose(channel -> greet(channel, setup).thenApply(ignored -> {
					directMessages.give(channel.getIdLong(), server);

					return venue(channel);
				}));
	}

	@Override
	public @NotNull CompletableFuture<ConversationVenue> adopt(
			@NotNull ConversationPersistence.Stored stored,
			@NotNull ConversationSetup setup
	) {
		long member = stored.getPeople().keySet().iterator().next();

		return jda.retrieveUserById(member).submit()
				.thenCompose(user -> user.openPrivateChannel().submit())
				.thenApply(DirectOpener::venue);
	}

	private static CompletableFuture<?> greet(PrivateChannel channel, ConversationSetup setup) {
		String greeting = setup.getTexts().getMessage() == null ? "" : setup.getTexts().getMessage();
		if (greeting.isBlank()) return channel.sendTyping().submit();

		return channel.sendMessage(greeting).submit();
	}

	private static ConversationVenue venue(PrivateChannel channel) {
		return new ConversationVenue(
				channel,
				ConversationType.DIRECT,
				user -> CompletableFuture.failedFuture(new UnsupportedOperationException("Nobody joins a direct message")),
				user -> CompletableFuture.failedFuture(new UnsupportedOperationException("Nobody leaves a direct message")),
				() -> CompletableFuture.completedFuture(null)
		);
	}
}
