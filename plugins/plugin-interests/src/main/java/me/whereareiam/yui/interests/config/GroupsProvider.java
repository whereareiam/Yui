package me.whereareiam.yui.interests.config;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.interests.model.Group;
import me.whereareiam.yui.interests.model.Groups;
import org.springframework.stereotype.Component;

/**
 * Reads the files of {@code groups/}; without the folder there are no groups and nothing is asked.
 */
@Component
public class GroupsProvider extends PluginConfigProvider<Groups> {
	@Override
	protected Groups load() {
		return new Groups(readFiles("groups", Group::new));
	}

	@Override
	public Class<Groups> getObjectType() {
		return Groups.class;
	}
}
