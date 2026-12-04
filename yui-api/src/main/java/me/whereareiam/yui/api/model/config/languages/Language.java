package me.whereareiam.yui.api.model.config.languages;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;

/**
 * One language members may declare they speak: the emoji its button shows and, optionally, the role members who
 * speak it get. Its name is a text of {@code messages/<locale>/languages.yml}.
 */
@Getter
@Setter
public class Language {
	private @Nullable String emoji;
	/** The id of the role members who speak it hold, written {@code role:}; without one, speaking it gives no role. */
	@JsonProperty("role")
	private @Nullable String roleId;
}
