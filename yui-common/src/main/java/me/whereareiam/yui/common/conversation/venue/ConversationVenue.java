package me.whereareiam.yui.common.conversation.venue;

import lombok.Value;
import me.whereareiam.yui.api.type.ConversationType;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.LongFunction;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Where a conversation is held, with what its type does to let people in, take them out and close it. A channel or
 * voice conversation lets people in through Authority, so its own admit and dismiss do nothing; who is present is who is
 * in its voice channel, and its name and member limit change only when they differ.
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

	/**
	 * @return who is in its voice channel, by user id, bots left out; empty unless it is a voice channel
	 */
	public @NotNull Set<Long> present() {
		if (!(channel instanceof AudioChannel audio)) return Set.of();

		return audio.getMembers().stream()
				.filter(member -> !member.getUser().isBot())
				.map(Member::getIdLong)
				.collect(Collectors.toUnmodifiableSet());
	}

	/**
	 * Gives the thread or channel the name, when it has another.
	 *
	 * @param name the name
	 * @return completes once it has it
	 */
	public @NotNull CompletableFuture<Void> rename(@NotNull String name) {
		if (!(channel instanceof GuildChannel named))
			return CompletableFuture.failedFuture(new UnsupportedOperationException("A direct message has no name"));
		if (named.getName().equals(name)) return CompletableFuture.completedFuture(null);

		return named.getManager().setName(name).submit();
	}

	/**
	 * Gives the voice channel the member limit, when it has another.
	 *
	 * @param limit 1 to 99, or 0 for none
	 * @return completes once it has it
	 */
	public @NotNull CompletableFuture<Void> limitUsers(int limit) {
		if (!(channel instanceof VoiceChannel voice))
			return CompletableFuture.failedFuture(new UnsupportedOperationException("Only a voice conversation has a member limit"));
		if (!VenueChannels.validLimit(limit))
			return CompletableFuture.failedFuture(new IllegalArgumentException("A member limit is 0 to 99, not " + limit));
		if (voice.getUserLimit() == limit) return CompletableFuture.completedFuture(null);

		return voice.getManager().setUserLimit(limit).submit();
	}
}
