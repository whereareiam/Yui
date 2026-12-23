package me.whereareiam.yui.api.language.model.config;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;

/**
 * One language members may declare they speak: the emoji its button shows. Its name is a text of {@code messages/<locale>/languages.yml}.
 */
@Getter
@Setter
public class Language {
	private @Nullable String emoji;
}
