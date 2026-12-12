package me.whereareiam.yui.api.exception;

import org.jetbrains.annotations.NotNull;

/**
 * A name Atlas cannot give the asked ids for: no file names it, it has nothing of the kind, or it stands for several
 * where one is needed.
 */
public class AtlasException extends IllegalArgumentException {
	public AtlasException(@NotNull String message) {
		super(message);
	}
}
