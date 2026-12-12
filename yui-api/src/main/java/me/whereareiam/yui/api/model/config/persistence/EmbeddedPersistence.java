package me.whereareiam.yui.api.model.config.persistence;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

/**
 * An H2 database in a file of Yui's data folder.
 *
 * <pre>{@code
 * type: H2
 * file: "database/yui"
 * }</pre>
 */
@Getter
@Setter
public final class EmbeddedPersistence extends Persistence {
	private @NotNull String file;
}
