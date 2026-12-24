package me.whereareiam.yui.identica.connection.model;

import lombok.Value;
import org.jetbrains.annotations.Nullable;

/**
 * What an instance's request tells of its network.
 */
@Value
public class Arrival {
	/**
	 * Whether no instance was online before.
	 */
	boolean first;
	/**
	 * The start of the instance this one replaces, or {@code null}.
	 */
	@Nullable String gone;
}
