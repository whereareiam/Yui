package me.whereareiam.yui.common.conversation.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.OpenConversation;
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
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Opens a temporary text channel in the first configured category with room (Discord allows 50 channels each),
 * visible to the members and the staff roles only. Closing deletes it.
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
	public ConversationType type() {
		return ConversationType.CHANNEL;
	}

	@Override
	public CompletableFuture<OpenConversation> open(String purpose, Set<Long> members, ConversationSetup setup) {
		Optional<Category> category = categories().stream()
				.map(jda::getCategoryById)
				.filter(Objects::nonNull)
				.filter(candidate -> candidate.getChannels().size() < CATEGORY_LIMIT)
				.findFirst();
		if (category.isEmpty())
			return CompletableFuture.failedFuture(new IllegalStateException("Every conversation category is full or missing"));

		return create(category.get(), purpose, members, setup)
				.thenCompose(channel -> greet(channel, members, setup)
						.thenApply(ignored -> conversation(purpose, members, setup, channel)));
	}

	@Override
	public CompletableFuture<OpenConversation> adopt(ConversationPersistence.Stored stored, ConversationSetup setup) {
		TextChannel channel = jda.getTextChannelById(stored.getChannel());
		if (channel == null)
			return CompletableFuture.failedFuture(new IllegalStateException("The channel " + stored.getChannel() + " is gone"));

		return CompletableFuture.completedFuture(conversation(stored.getPurpose(), stored.getMembers(), setup, channel));
	}

	// Every category a configured name stands for, in order.
	private List<Long> categories() {
		return config.getObject().getTypes().getChannel().getCategories().stream()
				.flatMap(category -> atlas.ids(category).stream())
				.toList();
	}

	private CompletableFuture<TextChannel> create(Category category, String purpose, Set<Long> members, ConversationSetup setup) {
		Guild guild = category.getGuild();
		ChannelAction<TextChannel> action = category.createTextChannel(Objects.requireNonNullElse(setup.getTexts().getName(), purpose))
				.addPermissionOverride(guild.getPublicRole(), null, EnumSet.of(Permission.VIEW_CHANNEL));
		for (long member : members)
			action = action.addMemberPermissionOverride(member, SPEAK, null);

		for (long staff : setup.getStaff().stream().flatMap(role -> atlas.ids(role).stream()).toList()) {
			Role role = guild.getRoleById(staff);
			if (role != null) action = action.addPermissionOverride(role, SPEAK, null);
		}

		return action.submit();
	}

	private static CompletableFuture<?> greet(TextChannel channel, Set<Long> members, ConversationSetup setup) {
		String greeting = ConversationOpener.greeting(members, setup);

		return greeting.isEmpty() ? CompletableFuture.completedFuture(null) : channel.sendMessage(greeting).submit();
	}

	private static OpenConversation conversation(String purpose, Set<Long> members, ConversationSetup setup, TextChannel channel) {
		OpenConversation.Kind kind = new OpenConversation.Kind(
				ConversationType.CHANNEL,
				() -> channel.delete().reason("The conversation closed").submit()
		);

		return new OpenConversation(purpose, members, channel, setup, kind);
	}
}
