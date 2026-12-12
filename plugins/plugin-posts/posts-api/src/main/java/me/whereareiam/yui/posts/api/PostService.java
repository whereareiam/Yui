package me.whereareiam.yui.posts.api;

import me.whereareiam.yui.posts.api.model.Post;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/**
 * The posts Yui keeps posted: the ones of Posts' files, and any a plugin adds.
 */
public interface PostService {
	/**
	 * Keeps a post posted, or takes the changes of one kept already: its message is posted, or edited in place when
	 * its text, look or buttons changed, or moved when its channel did. Its buttons are bound to their actions first;
	 * while Yui starts, a post with buttons is posted once every plugin started.
	 *
	 * @param post the post
	 * @throws IllegalArgumentException when it has more buttons than a message holds, or, after Yui started, when a
	 *                                  button names no action or its input or requirements do not fit
	 */
	void keep(@NotNull Post post);

	/**
	 * Stops keeping a post and deletes its message.
	 *
	 * @param id the post's id
	 */
	void drop(@NotNull String id);

	/**
	 * @return the posts kept now
	 */
	@NotNull Collection<Post> posts();
}
