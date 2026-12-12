package me.whereareiam.yui.api.model.config.channels;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * {@code channels.yml}: the categories and channels Yui makes and keeps, who may see each, and how changes that destroy
 * something are confirmed. Without the file Yui keeps no channel.
 *
 * <pre>{@code
 * confirmations: yui-confirmations
 * categories:
 *   staff:
 *     access:
 *       - level: moderate
 *         requires: [ { audience: moderator } ]
 *     channels:
 *       yui-confirmations: {}
 *   socialismus:
 *     access:
 *       - level: read
 *         requires: [ { arcadeya-products:owns: [socialismus] } ]
 *     channels:
 *       s-news:
 *         type: announcement
 *       s-help-ru:
 *         access:
 *           - level: write
 *             requires:
 *               - language: ru
 *               - arcadeya-products:owns: [socialismus]
 * channels:
 *   rules: {}
 * }</pre>
 *
 * <p>Keys are lower case letters, digits and {@code -}, and a channel's key is unique in the file: it is how Yui knows the
 * channel when it moves to another category. A channel's name and topic are texts of {@code messages/<locale>/channels.yml};
 * without a name the key is the name.</p>
 */
@Getter
@Setter
public class Channels {
	/**
	 * Where changes that wait for confirmation are announced: a channel's id, or the key of a channel of this file.
	 * Without one, they are only listed by {@code /yui authority pending}.
	 */
	private @Nullable String confirmations;

	/**
	 * Who may confirm or decline a waiting change; operators unless the file says otherwise.
	 */
	private @NotNull Requirements confirmers;

	/**
	 * How many members may lose access to one channel in one check before the change waits for confirmation, such as
	 * when a plugin whose condition a channel names has stopped; 10 unless the file says otherwise.
	 */
	@JsonProperty("mass-take")
	private int massTake;

	/**
	 * How often every member is checked again, for conditions that change with time, such as {@code joined: 7d}; every hour unless the
	 * file says otherwise.
	 */
	@JsonProperty("check-every")
	private @NotNull Duration checkEvery;

	/**
	 * The categories, in the order they are shown.
	 */
	private @NotNull Map<String, DeclaredCategory> categories;

	/**
	 * The channels outside any category, in the order they are shown.
	 */
	private @NotNull Map<String, DeclaredChannel> channels;
}
