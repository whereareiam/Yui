package me.whereareiam.yui.posts.config;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.posts.model.PostFiles;
import me.whereareiam.yui.posts.model.PostSettings;
import org.springframework.stereotype.Component;

/**
 * Reads the files of {@code posts/}; without the folder there are no posts.
 */
@Component
public class PostFilesProvider extends PluginConfigProvider<PostFiles> {
	@Override
	protected PostFiles load() {
		return new PostFiles(readFolder("posts", PostSettings.class));
	}

	@Override
	public Class<PostFiles> getObjectType() {
		return PostFiles.class;
	}
}
