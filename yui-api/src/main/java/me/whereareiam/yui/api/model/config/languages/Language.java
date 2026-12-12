package me.whereareiam.yui.api.model.config.languages;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import org.jetbrains.annotations.Nullable;

/**
 * One language members may declare they speak: the emoji its button shows and, optionally, the role members who
 * speak it get. Its name is a text of {@code messages/<locale>/languages.yml}.
 */
@Getter
@Setter
public class Language {
	private @Nullable String emoji;
	/** The role members who speak it hold, an Atlas name or an id; without one, speaking it gives no role. */
	private @Nullable RoleRef role;
}
