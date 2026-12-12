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
	 * its text or look changed, or moved when its channel did.
	 *
	 * @param post the post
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
