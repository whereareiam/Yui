package me.whereareiam.yui.api.atlas;

import net.dv8tion.jda.api.entities.Guild;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * A kind of thing an Atlas name can stand for: roles, categories, channels, users and emoji in Yui, and whatever a plugin
 * registers as a bean of its own. An Atlas file writes it under its name for one id or its plural for several.
 *
 * <pre>{@code
 * @Component
 * public class ForumTagKind implements AtlasKind {
 *     public String singular() { return "forum-tag"; }
 *     public String plural() { return "forum-tags"; }
 *     public Optional<String> describe(Guild guild, long id) { return tags.find(guild, id).map(ForumTag::getName); }
 * }
 * }</pre>
 */
public interface AtlasKind {
	/**
	 * @return its name in Atlas files for one id, such as {@code role}
	 */
	@NotNull String singular();

	/**
	 * @return its name in Atlas files for several ids, such as {@code roles}
	 */
	@NotNull String plural();

	/**
	 * Tells what the id is in the server, for {@code /yui atlas} and the check at startup.
	 *
	 * @param guild Yui's guild
	 * @param id    an id an Atlas name maps
	 * @return what Discord calls it, empty when the server has no such thing of this kind
	 */
	@NotNull Optional<String> describe(@NotNull Guild guild, long id);
}
