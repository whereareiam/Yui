package me.whereareiam.yui.common.authority.role;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.persistence.core.AuthorityPersistence;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.common.atlas.DefaultAtlas;
import me.whereareiam.yui.common.authority.layout.AuthorityAudit;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/**
 * Takes over an existing role a key of {@code roles/} names with {@code id:}, an id or a name of {@code atlas/}, instead
 * of making one.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class RoleTakeOver {
	private final @NotNull DefaultAtlas atlas;
	private final @NotNull AuthorityPersistence persistence;
	private final @NotNull AuthorityAudit audit;

	/**
	 * Takes over the existing role a key names, once: it is Yui's from now on.
	 *
	 * @param guild the server
	 * @param key   the key of {@code roles/}
	 * @param id    what its {@code id:} names, or {@code null} for a role Yui makes
	 * @return the role, empty when the key takes nothing over
	 * @throws IllegalStateException when the name stands for no role of the server, or several
	 */
	@NotNull Optional<Role> take(@NotNull Guild guild, @NotNull String key, @Nullable String id) {
		if (id == null) return Optional.empty();

		Set<Long> ids = atlas.fromFiles(DiscordKind.ROLE, id);
		String path = "roles/: " + key + ".id: " + id;
		if (ids.size() != 1) throw new IllegalStateException(path + " stands for " + ids.size() + " roles where one goes");

		Role role = guild.getRoleById(ids.iterator().next());
		if (role == null) throw new IllegalStateException(path + " is no role of the server");

		persistence.madeRole(key, role.getIdLong());
		audit.roleTaken(role, key);
		log.info("[Authority] Took over the role {} for {}", role.getName(), key);

		return Optional.of(role);
	}
}
