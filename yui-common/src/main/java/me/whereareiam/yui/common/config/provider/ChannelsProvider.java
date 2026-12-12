package me.whereareiam.yui.common.config.provider;

import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.api.model.config.channels.DeclaredCategory;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.common.config.template.ChannelsTemplate;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Reads {@code channels.yml}. Without a file Yui keeps no channel. Keys are lower case letters, digits and {@code -},
 * a channel's key is unique in the file, and {@code confirmations} names a channel's id or a channel of the file; a file
 * that breaks one of these stops Yui, naming the path.
 */
@Component
public class ChannelsProvider extends DefaultConfigProvider<Channels> {
	@Autowired
	private ChannelsTemplate template;

	@Override
	protected Channels load() {
		Channels channels = read("channels", template.supply(new Channels()));
		check(channels);

		return channels;
	}

	@Override
	public Class<Channels> getObjectType() {
		return Channels.class;
	}

	static void check(@NotNull Channels channels) {
		if (channels.getMassTake() < 0)
			throw new IllegalStateException("channels.yml: mass-take is 0 or more, not " + channels.getMassTake());

		Set<String> keys = new HashSet<>();
		for (Map.Entry<String, DeclaredCategory> category : channels.getCategories().entrySet()) {
			String path = "categories." + category.getKey();
			name(path, category.getKey());
			category.getValue().getChannels().keySet().forEach(channel -> channel(path + ".channels." + channel, channel, keys));
		}
		channels.getChannels().keySet().forEach(channel -> channel("channels." + channel, channel, keys));

		String confirmations = channels.getConfirmations();
		if (confirmations != null && !confirmations.chars().allMatch(Character::isDigit) && !keys.contains(confirmations))
			throw new IllegalStateException("channels.yml: confirmations is a channel's id or a channel of the file, not '"
					+ confirmations + "'");
	}

	private static void channel(String path, String key, Set<String> keys) {
		name(path, key);
		if (!keys.add(key))
			throw new IllegalStateException("channels.yml: " + path + " repeats the channel '" + key + "'; a channel's key is unique");
	}

	private static void name(String path, @NotNull String key) {
		if (!StyleColor.NAME.matcher(key).matches())
			throw new IllegalStateException("channels.yml: " + path + " is no key; write lower case letters, digits and -");
	}
}
