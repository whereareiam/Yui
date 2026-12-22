package me.whereareiam.yui.common.conversation.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import me.whereareiam.yui.common.conversation.venue.VenueChannels;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.requests.restaction.ChannelAction;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Opens a temporary text channel in the first of the setup's categories with room, the one a call names or those of
 * {@code defaults.channel.categories}, shut to everyone but Yui; Authority then lets in the people, the staff and the
 * setup's entries. Closing deletes it.
 */
@Component
@RequiredArgsConstructor
public class ChannelOpener implements ConversationOpener {
	private final @NotNull HomeGuild home;
	private final @NotNull VenueChannels channels;

	@Override
	public @NotNull ConversationType type() {
		return ConversationType.CHANNEL;
	}

	@Override
	public @NotNull CompletableFuture<ConversationVenue> open(
			@NotNull String purpose,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationSetup setup
	) {
		Optional<Category> category = channels.category(setup.getPlacement().getChannel().getCategories());
		if (category.isEmpty())
			return CompletableFuture.failedFuture(new IllegalStateException("Every conversation category is full or missing"));

		String name = Objects.requireNonNullElse(setup.getTexts().getName(), purpose);

		ChannelAction<TextChannel> made = category.get().createTextChannel(name);

		return VenueChannels.shut(made, category.get().getGuild(), EnumSet.of(Permission.VIEW_CHANNEL))
				.submit()
				.thenCompose(channel -> greet(channel, people, setup).thenApply(ignored -> VenueChannels.kept(channel, type())));
	}

	@Override
	public @NotNull CompletableFuture<ConversationVenue> adopt(
			@NotNull ConversationPersistence.Stored stored,
			@NotNull ConversationSetup setup
	) {
		TextChannel channel = home.channel(TextChannel.class, stored.getChannel());
		if (channel == null)
			return CompletableFuture.failedFuture(new IllegalStateException("The channel " + stored.getChannel() + " is gone"));

		return CompletableFuture.completedFuture(VenueChannels.kept(channel, type()));
	}

	private static CompletableFuture<?> greet(TextChannel channel, Map<Long, ConversationPart> people, ConversationSetup setup) {
		String greeting = ConversationOpener.greeting(people, setup);

		return greeting.isEmpty() ? CompletableFuture.completedFuture(null) : channel.sendMessage(greeting).submit();
	}
}
