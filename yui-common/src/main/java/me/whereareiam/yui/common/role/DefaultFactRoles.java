package me.whereareiam.yui.common.role;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.model.FactRole;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.service.FactRoles;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Changes roles in Yui's guild for facts: only those the member does not hold as asked, each logged, and the ones that
 * changed posted together as one {@code member.role} entry (category members).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultFactRoles implements FactRoles {
	private final @NotNull JDA jda;
	private final @NotNull ObjectProvider<Settings> settings;
	private final @NotNull RoleChangeEntry entry;

	@Override
	public @NotNull CompletableFuture<Void> hold(long member, @NotNull Collection<FactRole> holds) {
		Guild guild = jda.getGuildById(settings.getObject().getGuild());
		if (guild == null || holds.isEmpty()) return CompletableFuture.completedFuture(null);

		return guild.retrieveMemberById(member).submit()
				.thenCompose(found -> apply(guild, found, holds))
				.exceptionally(error -> {
					log.warn("[Roles] Could not change the roles of {}: {}", member, error.getMessage());
					return null;
				});
	}

	private CompletableFuture<Void> apply(Guild guild, Member member, Collection<FactRole> holds) {
		List<CompletableFuture<Optional<RoleChange>>> changes = holds.stream()
				.map(hold -> change(guild, member, hold))
				.flatMap(Optional::stream)
				.map(change -> submit(guild, member, change))
				.toList();

		return CompletableFuture.allOf(changes.toArray(CompletableFuture[]::new)).thenRun(() -> {
			List<RoleChange> done = changes.stream().map(CompletableFuture::join).flatMap(Optional::stream).toList();
			if (!done.isEmpty()) entry.post(member.getIdLong(), done);
		});
	}

	// A role to change: one Yui's guild has, which the member does not hold as asked.
	private Optional<RoleChange> change(Guild guild, Member member, FactRole hold) {
		Role role = guild.getRoleById(hold.getRoleId());
		if (role == null) {
			String verb = hold.isHeld() ? "give" : "take";
			log.warn("[Roles] No role {} in Yui's guild to {} for {}", hold.getRoleId(), verb, hold.getFact());
			return Optional.empty();
		}
		if (member.getRoles().contains(role) == hold.isHeld()) return Optional.empty();

		return Optional.of(new RoleChange(role, hold.isHeld(), hold.getFact()));
	}

	private CompletableFuture<Optional<RoleChange>> submit(Guild guild, Member member, RoleChange change) {
		Role role = change.getRole();
		var action = change.isGiven() ? guild.addRoleToMember(member, role) : guild.removeRoleFromMember(member, role);
		String verb = change.isGiven() ? "Gave" : "Took";

		return action.reason(change.getFact()).submit()
				.thenApply(done -> {
					log.info("[Roles] {} {} {} for {}", verb, member.getIdLong(), change.getRole().getName(), change.getFact());
					return Optional.of(change);
				})
				.exceptionally(error -> {
					log.warn("[Roles] Could not change {} of {} for {}: {}", role.getName(), member.getIdLong(), change.getFact(),
							error.getMessage());
					return Optional.empty();
				});
	}
}
