package me.whereareiam.yui.common.conversation.open;

import lombok.Value;
import me.whereareiam.yui.api.type.ConversationType;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.function.LongFunction;
import java.util.function.Supplier;

/**
 * Where a conversation is held, with what its type does to let people in, take them out and close it.
 */
@Value
public class ConversationVenue {
	@NotNull MessageChannel channel;
	@NotNull ConversationType type;

	/**
	 * Lets a user in; completes once they are.
	 */
	@NotNull LongFunction<CompletableFuture<Void>> admit;

	/**
	 * Takes a user out; completes once they are.
	 */
	@NotNull LongFunction<CompletableFuture<Void>> dismiss;

	/**
	 * Closes the channel the way the type does; completes once it is closed.
	 */
	@NotNull Supplier<CompletableFuture<Void>> closing;
}
