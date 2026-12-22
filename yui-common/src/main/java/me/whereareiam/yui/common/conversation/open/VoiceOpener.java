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
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.requests.restaction.ChannelAction;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Opens a temporary voice channel with the setup's name and member limit, in the first of the setup's categories with
 * room, the one a call names or those of {@code defaults.voice.categories}, shut to everyone but Yui; Authority then lets
 * in the people, the staff and the setup's entries. The greeting goes to its text chat. Closing deletes it.
 */
@Component
@RequiredArgsConstructor
public class VoiceOpener implements ConversationOpener {
	private final @NotNull HomeGuild home;
	private final @NotNull VenueChannels channels;

	@Override
	public @NotNull ConversationType type() {
		return ConversationType.VOICE;
	}

	@Override
	public @NotNull CompletableFuture<ConversationVenue> open(
			@NotNull String purpose,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationSetup setup
	) {
		Optional<Category> category = channels.category(setup.getPlacement().getVoice().getCategories());
		if (category.isEmpty())
			return CompletableFuture.failedFuture(new IllegalStateException("Every voice conversation category is full or missing"));

		String name = Objects.requireNonNullElse(setup.getTexts().getName(), purpose);
		EnumSet<Permission> shut = EnumSet.of(Permission.VIEW_CHANNEL, Permission.VOICE_CONNECT);

		int limit = setup.getPlacement().getVoice().getLimit();
		ChannelAction<VoiceChannel> made = category.get().createVoiceChannel(name).setUserlimit(limit);

		return VenueChannels.shut(made, category.get().getGuild(), shut)
				.submit()
				.thenCompose(channel -> greet(channel, people, setup).thenApply(ignored -> VenueChannels.kept(channel, type())));
	}

	@Override
	public @NotNull CompletableFuture<ConversationVenue> adopt(
			@NotNull ConversationPersistence.Stored stored,
			@NotNull ConversationSetup setup
	) {
		VoiceChannel channel = home.channel(VoiceChannel.class, stored.getChannel());
		if (channel == null)
			return CompletableFuture.failedFuture(new IllegalStateException("The voice channel " + stored.getChannel() + " is gone"));

		return CompletableFuture.completedFuture(VenueChannels.kept(channel, type()));
	}

	private static CompletableFuture<?> greet(VoiceChannel channel, Map<Long, ConversationPart> people, ConversationSetup setup) {
		String greeting = ConversationOpener.greeting(people, setup);

		return greeting.isEmpty() ? CompletableFuture.completedFuture(null) : channel.sendMessage(greeting).submit();
	}
}
