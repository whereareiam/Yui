package me.whereareiam.yui.posts.post;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.posts.api.PostService;
import me.whereareiam.yui.posts.api.model.Post;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Posts' {@link PostService}: holds the posts kept while the plugin runs and hands each change to
 * {@link PostPublisher}.
 */
@Component
@RequiredArgsConstructor
public class DefaultPostService implements PostService {
	private final Map<String, Post> kept = new ConcurrentHashMap<>();

	private final @NotNull PostPublisher publisher;

	@Override
	public void keep(@NotNull Post post) {
		kept.put(post.getId(), post);
		publisher.publish(post);
	}

	@Override
	public void drop(@NotNull String id) {
		kept.remove(id);
		publisher.delete(id);
	}

	@Override
	public @NotNull Collection<Post> posts() {
		return List.copyOf(kept.values());
	}

	/**
	 * @param id a post's id
	 * @return the post, while it is kept
	 */
	@NotNull Optional<Post> post(@NotNull String id) {
		return Optional.ofNullable(kept.get(id));
	}
}
