package me.whereareiam.yui.api.model.config.channels;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A file of {@code channels/}, or all of them read together: the categories and channels Yui makes and keeps, and who
 * may see each. Every file of the folder, in any folders, has this shape; without the folder Yui keeps no channel.
 *
 * <pre>{@code
 * # channels/software/socialismus.yml
 * categories:
 *   socialismus:
 *     order: 30
 *     access:
 *       - level: read
 *         requires: [ { interests:picked: [socialismus] } ]
 *     channels:
 *       s-chat: {}
 *       s-help-ru:
 *         access:
 *           - level: write
 *             requires:
 *               - language: ru
 *               - interests:picked: [socialismus]
 * channels:
 *   rules:
 *     id: rules
 *     access: []
 * }</pre>
 *
 * <p>Keys are lower case letters, digits and {@code -}; a category's key is unique among categories and a channel's
 * among channels, in all files: it is how Yui knows the channel when it moves to another category or file, and it is an
 * Atlas name of a category or channel. A channel's name and topic are texts of {@code messages/<locale>/channels.yml};
 * without a name the key is the name.</p>
 */
@Getter
@Setter
public class Channels {
	/**
	 * The categories, shown by their {@code order}, then by file and place in it.
	 */
	private @NotNull Map<String, DeclaredCategory> categories = new LinkedHashMap<>();

	/**
	 * The channels outside any category.
	 */
	private @NotNull Map<String, DeclaredChannel> channels = new LinkedHashMap<>();
}
