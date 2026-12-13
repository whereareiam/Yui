package me.whereareiam.yui.api.persistence.core;

import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Set;

/**
 * Keeps what Yui made and wrote for {@code channels/}, {@code roles/} and the channels plugins keep: which Discord
 * channel and role each declared key is, so Yui deletes only what it made and finds it again after a restart, and which
 * members' and roles' permission overwrites it wrote, so it takes back only its own.
 */
public interface AuthorityPersistence {
	/**
	 * @return the channels Yui made, their Discord ids by declared key
	 */
	@NotNull Map<String, Long> madeChannels();

	/**
	 * @param key     the declared key of a category or channel
	 * @param channel its Discord id
	 */
	void madeChannel(@NotNull String key, long channel);

	/**
	 * Forgets a channel Yui made, once it is deleted or let go.
	 *
	 * @param key its declared key
	 */
	void forgetChannel(@NotNull String key);

	/**
	 * @return the roles Yui made or took over, their Discord ids by key of {@code roles/}
	 */
	@NotNull Map<String, Long> madeRoles();

	/**
	 * @param key  a key of {@code roles/}
	 * @param role its Discord id
	 */
	void madeRole(@NotNull String key, long role);

	/**
	 * Forgets a role Yui kept, once it is deleted or let go.
	 *
	 * @param key its key
	 */
	void forgetRole(@NotNull String key);

	/**
	 * @param channel a channel, by id
	 * @return the members whose overwrite on it Yui wrote
	 */
	@NotNull Set<Long> overwrites(long channel);

	/**
	 * @param channel a channel, by id
	 * @param members members whose overwrite on it Yui wrote now
	 */
	void wroteOverwrites(long channel, @NotNull Set<Long> members);

	/**
	 * @param channel a channel, by id
	 * @param members members whose overwrite on it Yui removed, or let go
	 */
	void forgetOverwrites(long channel, @NotNull Set<Long> members);

	/**
	 * @param channel a channel, by id
	 * @return the roles whose overwrite on it Yui wrote
	 */
	@NotNull Set<Long> roleOverwrites(long channel);

	/**
	 * @param channel a channel, by id
	 * @param roles   roles whose overwrite on it Yui wrote now
	 */
	void wroteRoleOverwrites(long channel, @NotNull Set<Long> roles);

	/**
	 * @param channel a channel, by id
	 * @param roles   roles whose overwrite on it Yui removed, or let go
	 */
	void forgetRoleOverwrites(long channel, @NotNull Set<Long> roles);

	/**
	 * Forgets every overwrite Yui wrote on a channel, of members and of roles, once it is deleted or let go.
	 *
	 * @param channel the channel, by id
	 */
	void forgetChannelOverwrites(long channel);

	/**
	 * Forgets every overwrite Yui wrote for a member, once they left the server.
	 *
	 * @param member the member's user id
	 * @return the channels they had one on
	 */
	@NotNull Set<Long> forgetMember(long member);
}
