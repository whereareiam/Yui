package me.whereareiam.yui.links.api;

import me.whereareiam.yui.links.api.model.LinkTarget;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;

/**
 * Where a plugin says who linked an account. Links stores nothing: it knows of a target only what was said since Yui
 * started, and leaves its role as it is until {@link #replace} told all of its links.
 *
 * <pre>{@code
 * LinkTarget forum = LinkTarget.of("forum", "main");
 * links.replace(forum, Map.of(member, Set.of("account-7")));
 * links.linked(forum, other, "account-8");
 * }</pre>
 */
public interface LinkService {
	/**
	 * A member linked an account just now.
	 *
	 * @param target  what it is an account of
	 * @param member  the member's user id
	 * @param account the account's id, any text that tells it apart from the member's others
	 */
	void linked(@NotNull LinkTarget target, long member, @NotNull String account);

	/**
	 * An account is no longer linked. The member counts as linked while another one is.
	 *
	 * @param target  what it is an account of
	 * @param member  the member's user id
	 * @param account the account's id
	 */
	void unlinked(@NotNull LinkTarget target, long member, @NotNull String account);

	/**
	 * Takes all links of a target in place of what was known.
	 *
	 * @param target the target
	 * @param links  the ids of each member's accounts, by the member's user id
	 */
	void replace(@NotNull LinkTarget target, @NotNull Map<Long, Set<String>> links);
}
