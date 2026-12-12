package me.whereareiam.yui.posts.post;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.posts.api.model.Post;
import me.whereareiam.yui.posts.entity.PostMessageEntity;
import me.whereareiam.yui.posts.repository.PostMessageRepository;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.exceptions.ErrorHandler;
import net.dv8tion.jda.api.requests.ErrorResponse;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Puts posts into Discord and remembers their messages: posts one, edits it in place when it changed, moves it to
 * the bottom, deletes it. A post's message deleted by hand is posted again.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PostPublisher {
	private final @NotNull JDA jda;
	private final @NotNull PostMessageRepository repository;
	private final @NotNull PostRenderer renderer;

	/**
	 * Posts a post, or edits its message when what it shows changed, or posts it in its new channel and deletes the
	 * old message when its channel changed.
	 *
	 * @param kept the post
	 */
	void publish(@NotNull KeptPost kept) {
		Post post = kept.getPost();
		Optional<GuildMessageChannel> channel = channel(post);
		if (channel.isEmpty() || !written(post)) return;

		MessageCreateData message = renderer.message(kept);
		String digest = PostRenderer.digest(message);
		Optional<PostMessageEntity> row = repository.findById(post.getId());
		if (row.isEmpty()) {
			send(post, channel.get(), message, digest);
			return;
		}

		PostMessageEntity posted = row.get();
		if (posted.getChannelId() != post.getChannel()) {
			deleteMessage(posted);
			send(post, channel.get(), message, digest);
			return;
		}

		channel.get().retrieveMessageById(posted.getMessageId()).queue(
				existing -> {
					if (digest.equals(posted.getDigest())) return;

					existing.editMessage(MessageEditData.fromCreateData(message)).queue(edited -> {
						save(post, edited.getIdLong(), digest);
						log.info("[Posts] Edited {} in place", post.getId());
					});
				},
				new ErrorHandler(failure -> log.warn("[Posts] Cannot read the message of {}: {}", post.getId(), failure.getMessage()))
						.handle(ErrorResponse.UNKNOWN_MESSAGE, gone -> send(post, channel.get(), message, digest))
		);
	}

	/**
	 * Posts a post again at the bottom of its channel and deletes its old message.
	 *
	 * @param kept the post
	 */
	void move(@NotNull KeptPost kept) {
		Post post = kept.getPost();
		Optional<GuildMessageChannel> channel = channel(post);
		if (channel.isEmpty() || !written(post)) return;

		repository.findById(post.getId()).ifPresent(this::deleteMessage);

		MessageCreateData message = renderer.message(kept);
		send(post, channel.get(), message, PostRenderer.digest(message));
	}

	/**
	 * Deletes a post's message and forgets it.
	 *
	 * @param id the post's id
	 */
	void delete(@NotNull String id) {
		repository.findById(id).ifPresent(posted -> {
			deleteMessage(posted);
			repository.deleteById(id);
			log.info("[Posts] Deleted {}, no longer kept", id);
		});
	}

	private void send(Post post, GuildMessageChannel channel, MessageCreateData message, String digest) {
		channel.sendMessage(message).queue(
				sent -> {
					save(post, sent.getIdLong(), digest);
					log.info("[Posts] Posted {} in #{}", post.getId(), channel.getName());
				},
				failure -> log.warn("[Posts] Cannot post {} in #{}: {}", post.getId(), channel.getName(), failure.getMessage())
		);
	}

	private void save(Post post, long message, String digest) {
		repository.save(new PostMessageEntity(post.getId(), post.getChannel(), message, digest));
	}

	private void deleteMessage(PostMessageEntity posted) {
		GuildMessageChannel channel = jda.getChannelById(GuildMessageChannel.class, posted.getChannelId());
		if (channel == null) return;

		channel.deleteMessageById(posted.getMessageId()).queue(
				null,
				new ErrorHandler(failure -> log.warn("[Posts] Cannot delete the old message of {}: {}",
						posted.getPostId(), failure.getMessage()))
						.ignore(ErrorResponse.UNKNOWN_MESSAGE)
		);
	}

	private Optional<GuildMessageChannel> channel(Post post) {
		GuildMessageChannel channel = jda.getChannelById(GuildMessageChannel.class, post.getChannel());
		if (channel == null) log.warn("[Posts] {} names the channel {}, which Yui cannot see", post.getId(), post.getChannel());

		return Optional.ofNullable(channel);
	}

	private boolean written(Post post) {
		if (renderer.written(post)) return true;

		log.warn("[Posts] {} has no title or description in any language yet; it is not posted", post.getId());

		return false;
	}
}
