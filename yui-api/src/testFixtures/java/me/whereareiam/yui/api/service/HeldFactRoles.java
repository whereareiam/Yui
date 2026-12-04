package me.whereareiam.yui.api.service;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * {@link FactRoles} without Discord, for the tests of Yui and its plugins: notes each role a fact asks a member to
 * hold or not, in its order, instead of changing it in a guild, and completes at once.
 */
public final class HeldFactRoles implements FactRoles {
	private final List<Hold> holds = new ArrayList<>();

	@Override
	public @NotNull CompletableFuture<Void> hold(long member, @NotNull String roleId, boolean holds, @NotNull String fact) {
		this.holds.add(new Hold(member, roleId, holds, fact));

		return CompletableFuture.completedFuture(null);
	}

	/**
	 * @return the calls made so far, in their order
	 */
	public @NotNull List<Hold> holds() {
		return List.copyOf(holds);
	}

	/**
	 * One call: the member, the role's id, whether the member holds it now and the fact it follows.
	 */
	public record Hold(long member, @NotNull String roleId, boolean holds, @NotNull String fact) {
	}
}
