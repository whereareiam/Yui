package me.whereareiam.yui.common.fact;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.event.fluctlight.FluctlightClearedEvent;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.Facts;
import me.whereareiam.yui.common.role.FactRoleWriter;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.CompletableFuture;

/**
 * Makes roles follow facts: once a change is committed, the member holds the roles its source answers; a joining
 * member gets the roles of every source; a cleared profile ({@code /clear}) has every source forget the member, in the
 * clear's transaction so that whoever listens for the clear afterwards finds the facts gone, and each fact is
 * announced as changed.
 */
@Component
@RequiredArgsConstructor
public class FactRoleKeeper {
	private final @NotNull FactSources sources;
	private final @NotNull FactRoleWriter roles;
	private final @NotNull Facts facts;

	@TransactionalEventListener(fallbackExecution = true)
	public void onFactChanged(@NotNull FactChangedEvent event) {
		long member = event.getMember();
		sources.find(event.getFact()).ifPresent(source -> hold(member, source));
	}

	@EventListener
	public void onCleared(@NotNull FluctlightClearedEvent event) {
		long member = event.getFluctlight().getId();
		for (FactSource source : sources.all())
			if (sources.forget(source, member)) facts.changed(member, source);
	}

	/**
	 * Gives the member the roles of every source, as when they rejoin the server.
	 *
	 * @param member the member's user id
	 * @return completes once every source's roles are changed
	 */
	public @NotNull CompletableFuture<Void> restore(long member) {
		CompletableFuture<?>[] held = sources.all().stream()
				.map(source -> hold(member, source))
				.toArray(CompletableFuture[]::new);

		return CompletableFuture.allOf(held);
	}

	private CompletableFuture<Void> hold(long member, FactSource source) {
		return roles.hold(member, source.fact(), sources.roles(source, member));
	}
}
