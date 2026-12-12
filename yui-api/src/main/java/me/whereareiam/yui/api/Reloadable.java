package me.whereareiam.yui.api;

import org.jetbrains.annotations.NotNull;

/**
 * Something {@code /yui reload} reloads, such as a configuration file and what is built on it.
 *
 * <p>Yui finds every bean of this type by itself, in its own context and in each running plugin's, and reloads them
 * stage by stage: every file first, then the names others refer to, then what uses them. Within a stage Yui's own go
 * first, then each plugin's in the order the plugins started, each in the order of its context.</p>
 */
public interface Reloadable {
	/**
	 * Reloads the component's configuration and state.
	 */
	void reload();

	/**
	 * @return when this reloads among the others; {@link Stage#USE} unless it reads a file or gives names
	 */
	default @NotNull Stage stage() {
		return Stage.USE;
	}

	/**
	 * The stages of a reload, in the order they run.
	 */
	enum Stage {
		/**
		 * Reads a file again, as every configuration provider does.
		 */
		FILE,

		/**
		 * Gives names again that others refer to, such as the audiences that {@code requires:} lists name.
		 */
		NAME,

		/**
		 * Builds again on the files and names: binds requirements, checks styles, syncs what the files list.
		 */
		USE
	}
}
