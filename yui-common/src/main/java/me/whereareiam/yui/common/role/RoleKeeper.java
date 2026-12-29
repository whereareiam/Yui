package me.whereareiam.yui.common.role;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.service.HomeGuild;
import net.dv8tion.jda.api.entities.Guild;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Gives and takes the roles of {@code roles/} by their {@code when}: once a changed fact is committed, the roles that
 * follow it; for a joining member or after {@code roles/} is applied, every one; and when a {@code when} role changes
 * by hand in Discord, just that role.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoleKeeper {
	private final @NotNull HomeGuild home;
	private final @NotNull RoleConditions conditions;
	private final @NotNull RoleWriter writer;

	@TransactionalEventListener(fallbackExecution = true)
	public void onFactChanged(@NotNull FactChangedEvent event) {
		hold(event.getMember(), conditions.following(event.getFact()));
	}

	/**
	 * Gives the member every role whose {@code when} they pass, as when they rejoin the server.
	 *
	 * @param member the member's user id
	 * @return completes once the roles are changed
	 */
	public @NotNull CompletableFuture<Void> restore(long member) {
		return hold(member, conditions.all());
	}

	/**
	 * Checks every non-bot member currently in the guild against all {@code when} roles, such as after {@code roles/}
	 * adds a new role on startup or reload.
	 *
	 * @return completes once every member has been checked
	 */
	public @NotNull CompletableFuture<Void> restoreAll() {
		Guild guild = home.guild();
		if (guild == null) return CompletableFuture.completedFuture(null);

		List<String> all = conditions.all();
		if (all.isEmpty()) return CompletableFuture.completedFuture(null);

		CompletableFuture<?>[] checks = guild.getMembers().stream()
				.filter(member -> !member.getUser().isBot())
				.map(member -> hold(member.getIdLong(), all))
				.toArray(CompletableFuture[]::new);

		return CompletableFuture.allOf(checks);
	}

	/**
	 * Re-checks any {@code when} role whose Discord id appears in {@code changedRoleIds}, so manual edits in Discord
	 * cannot drift from facts.
	 *
	 * @param member         the member's user id
	 * @param changedRoleIds Discord role ids that were added or removed
	 * @return completes once matching roles are reconciled
	 */
	public @NotNull CompletableFuture<Void> enforce(long member, @NotNull Collection<Long> changedRoleIds) {
		if (changedRoleIds.isEmpty()) return CompletableFuture.completedFuture(null);

		Set<Long> changed = Set.copyOf(changedRoleIds);
		List<String> affected = conditions.all().stream()
				.filter(key -> writer.roleId(key).map(changed::contains).orElse(false))
				.toList();

		return hold(member, affected);
	}

	// A member Yui cannot find, such as one who left, or a check that failed, is logged and completes too.
	private CompletableFuture<Void> hold(long member, List<String> roles) {
		if (roles.isEmpty()) return CompletableFuture.completedFuture(null);

		return home.member(member)
				.thenCompose(found -> conditions.check(found, roles).thenCompose(held -> writer.hold(found, held)))
				.exceptionally(error -> {
					log.warn("[Roles] Could not check the roles of {}: {}", member, error.getMessage());
					return null;
				});
	}
}
