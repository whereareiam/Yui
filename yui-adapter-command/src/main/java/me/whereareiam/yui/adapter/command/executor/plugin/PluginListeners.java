package me.whereareiam.yui.adapter.command.executor.plugin;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * The ids of {@code /plugin}'s buttons, shared by {@link PluginCommand}, which listens to them, and the parts that
 * draw them.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class PluginListeners {
	/**
	 * A view's button; the payload is the action of the {@link Category}.
	 */
	static final String CATEGORY = "command_plugin_category";

	/**
	 * A listed plugin's button; the payload is the view's action and the plugin's id, as {@code action|id}.
	 */
	static final String SELECT = "command_plugin_select";

	static final String BACK = "command_plugin_back";
	static final String RELOAD_ALL = "command_plugin_reload_all";
	static final String RELOAD_ALL_CONFIRM = "command_plugin_reload_all_confirm";
	static final String RELOAD_ALL_CANCEL = "command_plugin_reload_all_cancel";
}
