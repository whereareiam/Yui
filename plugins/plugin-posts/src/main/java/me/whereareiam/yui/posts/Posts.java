package me.whereareiam.yui.posts;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.persistence.Tables;
import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import me.whereareiam.yui.posts.post.FilePosts;
import me.whereareiam.yui.posts.post.NewestWatcher;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Posts, a plugin of Yui: messages Yui keeps posted, such as the rules, written in files and kept in place or kept as
 * the newest message of a chat, and {@code /embed}, which posts or edits a message as Yui. Its folder
 * {@code plugins/posts/} holds {@code posts/}, any number of files of posts, {@code commands.yml} and
 * {@code messages/<locale>/}, where {@code posts/} holds the posts' texts in files of the same names.
 */
@Plugin
@Tables
@RequiredArgsConstructor
public class Posts implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "posts";

	private final ObjectProvider<FilePosts> files;
	private final ObjectProvider<NewestWatcher> newest;

	@Override
	public void enable(ExtensionContext context) {
		files.getObject().sync();
		newest.getObject().start();
	}
}
