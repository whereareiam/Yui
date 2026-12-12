package me.whereareiam.yui.common.conversation.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.requests.restaction.ChannelAction;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Opens a temporary text channel in the first configured category with room (Discord allows 50 channels each),
 * visible to the people in it and the staff roles only. Closing deletes it.
 */
@Component
@RequiredArgsConstructor
public class ChannelOpener implements ConversationOpener {
	private static final int CATEGORY_LIMIT = 50;
	private static final EnumSet<Permission> SPEAK = EnumSet.of(
			Permission.VIEW_CHANNEL,
			Permission.MESSAGE_SEND,
			Permission.MESSAGE_HISTORY,
			Permission.MESSAGE_EXT_EMOJI,
			Permission.MESSAGE_ATTACH_FILES
	);

	private final @NotNull JDA jda;
	private final @NotNull ObjectProvider<Conversations> config;
	private final @NotNull Atlas atlas;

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
		Optional<Category> category = categories().stream()
				.map(jda::getCategoryById)
				.filter(Objects::nonNull)
				.filter(candidate -> candidate.getChannels().size() < CATEGORY_LIMIT)
				.findFirst();
		if (category.isEmpty())
			return CompletableFuture.failedFuture(new IllegalStateException("Every conversation category is full or missing"));

		return create(category.get(), purpose, people, setup)
				.thenCompose(channel -> greet(channel, people, setup).thenApply(ignored -> venue(channel)));
	}

	@Override
	public @NotNull CompletableFuture<ConversationVenue> adopt(
			@NotNull ConversationPersistence.Stored stored,
			@NotNull ConversationSetup setup
	) {
		TextChannel channel = jda.getTextChannelById(stored.getChannel());
		if (channel == null)
			return CompletableFuture.failedFuture(new IllegalStateException("The channel " + stored.getChannel() + " is gone"));

		return CompletableFuture.completedFuture(venue(channel));
	}

	// Every category a configured name stands for, in order.
	private List<Long> categories() {
		return config.getObject().getTypes().getChannel().getCategories().stream()
				.flatMap(category -> atlas.ids(category).stream())
				.toList();
	}

	private CompletableFuture<TextChannel> create(
			Category category,
			String purpose,
			Map<Long, ConversationPart> people,
			ConversationSetup setup
	) {
		Guild guild = category.getGuild();
		ChannelAction<TextChannel> action = category.createTextChannel(Objects.requireNonNullElse(setup.getTexts().getName(), purpose))
				.addPermissionOverride(guild.getPublicRole(), null, EnumSet.of(Permission.VIEW_CHANNEL));
		for (long person : people.keySet())
			action = action.addMemberPermissionOverride(person, SPEAK, null);

		for (long staff : setup.getStaff().stream().flatMap(role -> atlas.ids(role).stream()).toList()) {
			Role role = guild.getRoleById(staff);
			if (role != null) action = action.addPermissionOverride(role, SPEAK, null);
		}

		return action.submit();
	}

	private static CompletableFuture<?> greet(TextChannel channel, Map<Long, ConversationPart> people, ConversationSetup setup) {
		String greeting = ConversationOpener.greeting(people, setup);

		return greeting.isEmpty() ? CompletableFuture.completedFuture(null) : channel.sendMessage(greeting).submit();
	}

	private static ConversationVenue venue(TextChannel channel) {
		return new ConversationVenue(
				channel,
				ConversationType.CHANNEL,
				user -> channel.getManager().putMemberPermissionOverride(user, SPEAK, null).submit(),
				user -> channel.getManager().removePermissionOverride(user).submit(),
				() -> channel.delete().reason("The conversation closed").submit()
		);
	}
}
