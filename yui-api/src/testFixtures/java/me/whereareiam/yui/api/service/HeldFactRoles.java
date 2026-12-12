package me.whereareiam.yui.api.service;

import me.whereareiam.yui.api.model.FactRole;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * {@link FactRoles} without Discord, for the tests of Yui and its plugins: notes each role a fact asks a member to
 * hold or not, in its order, instead of changing it in a guild, and completes at once.
 */
public final class HeldFactRoles implements FactRoles {
	private final List<Held> holds = new ArrayList<>();

	@Override
	public @NotNull CompletableFuture<Void> hold(long member, @NotNull Collection<FactRole> holds) {
		holds.forEach(hold -> this.holds.add(new Held(member, hold.getRoleId(), hold.isHeld(), hold.getFact())));

		return CompletableFuture.completedFuture(null);
	}

	/**
	 * @return the roles asked for so far, in their order
	 */
	public @NotNull List<Held> holds() {
		return List.copyOf(holds);
	}

	/**
	 * One role asked for: the member, the role's id, whether the member holds it now and the fact it follows.
	 */
	public record Held(long member, @NotNull String roleId, boolean holds, @NotNull String fact) {
	}
}
