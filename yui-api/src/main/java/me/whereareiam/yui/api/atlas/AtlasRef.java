package me.whereareiam.yui.api.atlas;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/**
 * What a setting writes where it means a role, channel or another thing of a kind: an Atlas name, or the id itself. Yui
 * checks a name when it reads the file, so a name Atlas does not know, or one without this kind, stops Yui with its
 * path; a setting of one thing also refuses a name that stands for several. {@link Atlas#ids} gives the ids when they are
 * needed, so they follow a reload.
 */
@Getter
@EqualsAndHashCode
public abstract class AtlasRef {
	/**
	 * What the file says: a name, such as {@code staff}, or an id.
	 */
	private final @NotNull String text;

	protected AtlasRef(@NotNull String text) {
		this.text = text.trim();
	}

	/**
	 * @return the kind its name is looked up in
	 */
	public abstract @NotNull AtlasKind kind();

	/**
	 * @return whether the file wrote an id rather than a name
	 */
	public boolean isId() {
		return !text.isEmpty() && text.chars().allMatch(Character::isDigit);
	}

	@Override
	public @NotNull String toString() {
		return text;
	}
}
