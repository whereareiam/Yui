package me.whereareiam.yui.common.role;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.exception.AtlasException;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Makes a member hold roles as they should: only those the member does not hold as asked change, each logged with its
 * reason, and the ones that changed are posted together as one {@code member.role} entry (category members).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleWriter {
	private final @NotNull Atlas atlas;
	private final @NotNull RoleChangeEntry entry;

	/**
	 * @param member the member
	 * @param roles  the roles, as the member should hold them
	 * @return completes once the roles are changed; a role Yui cannot find, or a change Discord refuses, is logged and
	 * completes too
	 */
	@NotNull CompletableFuture<Void> hold(@NotNull Member member, @NotNull Collection<HeldRole> roles) {
		Guild guild = member.getGuild();
		List<CompletableFuture<Optional<RoleChange>>> changes = roles.stream()
				.map(role -> change(guild, member, role))
				.flatMap(Optional::stream)
				.map(change -> submit(guild, member, change))
				.toList();

		return CompletableFuture.allOf(changes.toArray(CompletableFuture[]::new)).thenRun(() -> {
			List<RoleChange> done = changes.stream().map(CompletableFuture::join).flatMap(Optional::stream).toList();
			if (!done.isEmpty()) entry.post(member.getIdLong(), done);
		});
	}

	// A role to change: one Yui's guild has, which the member does not hold as asked.
	private Optional<RoleChange> change(Guild guild, Member member, HeldRole asked) {
		Optional<Role> role = role(guild, asked);
		if (role.isEmpty()) {
			log.warn("[Roles] No role {} in Yui's guild to {} for {}", asked.getRole(), asked.isHeld() ? "give" : "take",
					asked.getReason());
			return Optional.empty();
		}
		if (member.getRoles().contains(role.get()) == asked.isHeld()) return Optional.empty();

		return Optional.of(new RoleChange(role.get(), asked.isHeld(), asked.getReason()));
	}

	/**
	 * @param key a role's key in {@code roles/}
	 * @return its Discord id, empty when Atlas does not map it
	 */
	@NotNull Optional<Long> roleId(@NotNull String key) {
		try {
			return Optional.of(atlas.id(RoleRef.of(key)));
		} catch (AtlasException unknown) {
			return Optional.empty();
		}
	}

	private Optional<Role> role(Guild guild, HeldRole asked) {
		try {
			return Optional.ofNullable(guild.getRoleById(atlas.id(asked.getRole())));
		} catch (AtlasException unknown) {
			return Optional.empty();
		}
	}

	private CompletableFuture<Optional<RoleChange>> submit(Guild guild, Member member, RoleChange change) {
		Role role = change.getRole();
		var action = change.isGiven() ? guild.addRoleToMember(member, role) : guild.removeRoleFromMember(member, role);
		String verb = change.isGiven() ? "Gave" : "Took";

		return action.reason(change.getReason()).submit()
				.thenApply(done -> {
					log.info("[Roles] {} {} {} for {}", verb, member.getIdLong(), role.getName(), change.getReason());
					return Optional.of(change);
				})
				.exceptionally(error -> {
					log.warn("[Roles] Could not change {} of {} for {}: {}", role.getName(), member.getIdLong(), change.getReason(),
							error.getMessage());
					return Optional.empty();
				});
	}
}
