package me.whereareiam.yui.installation.api.model.config;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.update.type.UpdateCheck;
import me.whereareiam.yui.api.update.type.UpdateWarning;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * How often the updater looks for new versions, of what, and what it warns about.
 */
@Getter
@Setter
public class UpdaterSettings {
	private @NotNull Duration interval;
	private @NotNull Set<UpdateCheck> check;
	private @NotNull Set<UpdateWarning> warn;
}
