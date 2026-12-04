package me.whereareiam.yui.api.type;

/**
 * Who supplies a set of command definitions: Yui itself ({@link #INTERNAL}) or a plugin ({@link #EXTERNAL}). A
 * {@link me.whereareiam.yui.api.command.DefinitionProvider} states its source, so a plugin's definitions are removed
 * with the plugin.
 */
public enum Source {
	INTERNAL,
	EXTERNAL
}
