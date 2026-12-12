package me.whereareiam.yui.posts.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/post.yml}: what Posts adds to a post, around the texts an installation writes for it.
 */
@Messages("posts.post")
public interface PostMessages {
	@Default("Read in my language")
	@NotNull Message translate();

	@Default("This post is no longer kept.")
	@NotNull Message gone();
}
