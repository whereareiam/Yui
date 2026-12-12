package me.whereareiam.yui.api.plugin.collection;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;

/**
 * A bean in a {@link PluginCollection}, with the plugin it came from, so the offering plugin can name it under that
 * plugin's id ({@code tickets:open}).
 *
 * @param <T> the type of bean collected
 */
@Getter
@ToString
@EqualsAndHashCode
@RequiredArgsConstructor
public final class CollectedBean<T> {
	/**
	 * The id of the plugin whose context holds the bean.
	 */
	private final @NotNull String plugin;
	private final @NotNull T bean;
}
