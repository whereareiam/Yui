package me.whereareiam.yui.posts.post;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionService;
import me.whereareiam.yui.posts.api.PostService;
import me.whereareiam.yui.posts.api.model.Post;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Posts' {@link PostService}: holds the posts kept while the plugin runs, with their buttons bound to their actions,
 * and hands each change to {@link PostPublisher} once its buttons were checked.
 */
@Component
@RequiredArgsConstructor
public class DefaultPostService implements PostService {
	private final Map<String, KeptPost> kept = new ConcurrentHashMap<>();

	private final @NotNull PostPublisher publisher;
	private final @NotNull ActionService actions;

	@Override
	public void keep(@NotNull Post post) {
		keep(post, "the post " + post.getId());
	}

	/**
	 * Keeps a post, naming its problems by where it is written.
	 *
	 * @param post  the post
	 * @param place where it is written, such as {@code plugins/posts/posts/server: rules}
	 * @throws IllegalArgumentException when it has more buttons than a message holds, or a button does not hold
	 */
	void keep(@NotNull Post post, @NotNull String place) {
		int buttons = post.getButtons().size() + (post.isTranslate() ? 1 : 0);
		if (buttons > Post.MAX_BUTTONS)
			throw new IllegalArgumentException(place + ".buttons: a message holds at most " + Post.MAX_BUTTONS
					+ " buttons, the translate button among them");

		KeptPost now = new KeptPost(post, bind(post, place));
		KeptPost before = kept.put(post.getId(), now);
		if (before != null) before.close();

		now.checked().thenRun(() -> {
			if (kept.get(post.getId()) == now) publisher.publish(now);
		});
	}

	@Override
	public void drop(@NotNull String id) {
		KeptPost dropped = kept.remove(id);
		if (dropped != null) dropped.close();
		publisher.delete(id);
	}

	@Override
	public @NotNull Collection<Post> posts() {
		return kept.values().stream().map(KeptPost::getPost).toList();
	}

	/**
	 * @return the posts kept now, with their buttons
	 */
	@NotNull Collection<KeptPost> kept() {
		return List.copyOf(kept.values());
	}

	/**
	 * @param id a post's id
	 * @return the post, while it is kept
	 */
	@NotNull Optional<KeptPost> post(@NotNull String id) {
		return Optional.ofNullable(kept.get(id));
	}

	// Every button bound, or none: one that does not hold lets go of those bound before it.
	private List<ActionBinding> bind(Post post, String place) {
		List<ActionBinding> bound = new ArrayList<>();
		try {
			List<ActionButton> buttons = post.getButtons();
			for (int index = 0; index < buttons.size(); index++)
				bound.add(actions.bind(place + ".buttons[" + index + "]", buttons.get(index)));
		} catch (IllegalArgumentException problem) {
			bound.forEach(ActionBinding::close);
			throw problem;
		}

		return List.copyOf(bound);
	}
}
