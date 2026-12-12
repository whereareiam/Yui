package me.whereareiam.yui.api.atlas;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Names for the roles, channels, categories and other things of the server, as the files in {@code atlas/} give them:
 * each name says what it is per kind, one id or several. Settings name things through {@link AtlasRef}s; code asks
 * Atlas for their ids when it needs them, so they follow {@code /yui reload}.
 *
 * <pre>{@code
 * # atlas/staff.yml
 * staff:
 *   roles: ["1210216071173378118", "1209471775805800478"]
 *
 * Set<Long> staff = atlas.ids(RoleRef.of("staff"));
 * }</pre>
 */
public interface Atlas {
	/**
	 * @param ref a name or an id
	 * @return the ids it stands for: the id itself, or every id its name has of the reference's kind
	 * @throws me.whereareiam.yui.api.exception.AtlasException when Atlas has no such name of that kind
	 */
	@NotNull Set<Long> ids(@NotNull AtlasRef ref);

	/**
	 * @param ref a name or an id that stands for one thing
	 * @return its id
	 * @throws me.whereareiam.yui.api.exception.AtlasException when Atlas has no such name of that kind, or it stands for
	 *                                                         several
	 */
	long id(@NotNull AtlasRef ref);

	/**
	 * The ids of a name or an id in a kind of a plugin's own, which has no reference type.
	 *
	 * @param kind the kind
	 * @param text a name or an id
	 * @return the ids it stands for
	 * @throws me.whereareiam.yui.api.exception.AtlasException when Atlas has no such name of that kind
	 */
	@NotNull Set<Long> ids(@NotNull AtlasKind kind, @NotNull String text);

	/**
	 * @param kind a kind
	 * @return every name that has the kind, with its ids, in alphabetical order
	 */
	@NotNull Map<String, Set<Long>> names(@NotNull AtlasKind kind);

	/**
	 * @return every kind now: Discord's and those of running plugins
	 */
	@NotNull List<AtlasKind> kinds();

	/**
	 * @param key a kind's name in Atlas files, singular or plural
	 * @return the kind, Yui's or a running plugin's
	 */
	@NotNull Optional<AtlasKind> kind(@NotNull String key);
}
