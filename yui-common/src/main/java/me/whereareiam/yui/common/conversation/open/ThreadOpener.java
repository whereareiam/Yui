package me.whereareiam.yui.common.conversation.open;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.type.ConversationType;
import me.whereareiam.yui.common.conversation.ConversationSetup;
import me.whereareiam.yui.common.conversation.venue.ConversationVenue;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Opens a private thread under the setup's parent channel, lets everyone in with the staff's members, and greets them.
 * Discord archives it after {@code types.thread.archive} without messages; closing archives and locks it, so it stays
 * readable for staff, and opening it again unlocks it.
 */
@Component
@RequiredArgsConstructor
public class ThreadOpener implements ConversationOpener {
	private final @NotNull HomeGuild home;
	private final @NotNull ObjectProvider<Conversations> config;
	private final @NotNull Atlas atlas;

	@Override
	public @NotNull ConversationType type() {
		return ConversationType.THREAD;
	}

	@Override
	public @NotNull CompletableFuture<ConversationVenue> open(
			@NotNull String purpose,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationSetup setup
	) {
		ChannelRef parentRef = setup.getPlacement().getThread().getParent();
		TextChannel parent = parentRef == null ? null : home.channel(TextChannel.class, atlas.id(parentRef));
		if (parent == null)
			return CompletableFuture.failedFuture(new IllegalStateException("No text channel " + parentRef + " to make threads under"));

		Conversations.ThreadKind thread = config.getObject().getTypes().getThread();
		String name = Objects.requireNonNullElse(setup.getTexts().getName(), purpose);

		return parent.createThreadChannel(name, true)
				.setInvitable(thread.isInvitable())
				.setAutoArchiveDuration(archive(thread))
				.submit()
				.thenCompose(channel -> join(channel, people, setup)
						.thenCompose(ignored -> greet(channel, people, setup))
						.thenApply(ignored -> venue(channel)));
	}

	@Override
	public @NotNull CompletableFuture<ConversationVenue> adopt(
			@NotNull ConversationPersistence.Stored stored,
			@NotNull ConversationSetup setup
	) {
		ThreadChannel channel = home.channel(ThreadChannel.class, stored.getChannel());
		if (channel == null || channel.isLocked())
			return CompletableFuture.failedFuture(new IllegalStateException("The thread " + stored.getChannel() + " is gone or closed"));

		return CompletableFuture.completedFuture(venue(channel));
	}

	@Override
	public @NotNull CompletableFuture<ConversationVenue> reopen(
			@NotNull ThreadChannel thread,
			@NotNull Map<Long, ConversationPart> people,
			@NotNull ConversationSetup setup
	) {
		return thread.getManager().setArchived(false).setLocked(false).submit()
				.thenCompose(ignored -> join(thread, people, setup))
				.thenApply(ignored -> venue(thread));
	}

	private CompletableFuture<?> join(ThreadChannel channel, Map<Long, ConversationPart> people, ConversationSetup setup) {
		Set<Long> everyone = new LinkedHashSet<>(people.keySet());
		for (RoleRef staff : setup.getStaff())
			for (long id : atlas.ids(staff)) {
				Role role = channel.getGuild().getRoleById(id);
				if (role != null) channel.getGuild().getMembersWithRoles(role).stream().map(Member::getIdLong).forEach(everyone::add);
			}

		return CompletableFuture.allOf(everyone.stream()
				.map(person -> channel.addThreadMemberById(person).submit())
				.toArray(CompletableFuture[]::new));
	}

	private static CompletableFuture<?> greet(ThreadChannel channel, Map<Long, ConversationPart> people, ConversationSetup setup) {
		String greeting = ConversationOpener.greeting(people, setup);

		return greeting.isEmpty() ? CompletableFuture.completedFuture(null) : channel.sendMessage(greeting).submit();
	}

	private static ThreadChannel.AutoArchiveDuration archive(Conversations.ThreadKind thread) {
		int minutes = (int) (thread.getArchive().getSeconds() / 60);

		return ThreadChannel.AutoArchiveDuration.fromKey(minutes);
	}

	private static ConversationVenue venue(ThreadChannel channel) {
		return new ConversationVenue(
				channel,
				ConversationType.THREAD,
				user -> channel.addThreadMemberById(user).submit(),
				user -> channel.removeThreadMemberById(user).submit(),
				() -> channel.getManager().setArchived(true).setLocked(true).submit()
		);
	}
}
