package me.whereareiam.yui.links.api;

import me.whereareiam.yui.links.api.model.LinkTarget;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * {@link LinkService} without Links, for the tests of a plugin that brings accounts: it keeps who is linked and gives no
 * role.
 */
public final class InMemoryLinkService implements LinkService {
	private final Map<LinkTarget, Map<Long, Set<String>>> links = new HashMap<>();

	/**
	 * @param target a target
	 * @return the ids of each member's accounts, by the member's user id
	 */
	public @NotNull Map<Long, Set<String>> of(@NotNull LinkTarget target) {
		return links.getOrDefault(target, Map.of());
	}

	/**
	 * @param target a target
	 * @return whether all its links were told
	 */
	public boolean isTold(@NotNull LinkTarget target) {
		return links.containsKey(target);
	}

	@Override
	public void linked(@NotNull LinkTarget target, long member, @NotNull String account) {
		if (isTold(target)) links.get(target).computeIfAbsent(member, user -> new HashSet<>()).add(account);
	}

	@Override
	public void unlinked(@NotNull LinkTarget target, long member, @NotNull String account) {
		if (!isTold(target)) return;

		links.get(target).computeIfPresent(member, (user, accounts) -> {
			accounts.remove(account);
			return accounts.isEmpty() ? null : accounts;
		});
	}

	@Override
	public void replace(@NotNull LinkTarget target, @NotNull Map<Long, Set<String>> links) {
		Map<Long, Set<String>> copy = new HashMap<>();
		links.forEach((member, accounts) -> copy.put(member, new HashSet<>(accounts)));
		this.links.put(target, copy);
	}
}
