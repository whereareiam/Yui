package me.whereareiam.yui.common.authority.file;

import me.whereareiam.yui.api.channel.model.config.Channels;
import me.whereareiam.yui.common.configuration.ConfigFolder;
import me.whereareiam.yui.common.configuration.DefaultConfigProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

/**
 * Reads every file under {@code channels/}, in any folders, into one layout. Without the folder Yui keeps no channel.
 */
@Component
@DependsOn("atlasProvider")
public class ChannelsProvider extends DefaultConfigProvider<Channels> {
	private static final String FOLDER = "channels";

	@Override
	protected @NotNull Channels load() {
		ChannelFiles files = new ChannelFiles();
		for (String file : ConfigFolder.files(folder().resolve(FOLDER), extension()))
			files.add(file, read(FOLDER + "/" + file, new Channels()));

		return files.merged();
	}

	@Override
	public Class<Channels> getObjectType() {
		return Channels.class;
	}
}
