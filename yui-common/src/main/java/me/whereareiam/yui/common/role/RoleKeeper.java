package me.whereareiam.yui.common.role;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.service.HomeGuild;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Gives and takes the roles of {@code roles/} by their {@code when}: once a changed fact is committed, the roles that
 * follow it, and for a joining member every one.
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
