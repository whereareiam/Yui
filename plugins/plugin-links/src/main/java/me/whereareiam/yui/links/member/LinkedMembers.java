package me.whereareiam.yui.links.member;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.Facts;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.links.api.model.LinkTarget;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The fact that a member linked an account of a target. The sources keep the links; this is what they said last, held
 * only while Yui runs. Until all links of a target were told, nobody can tell who is linked, and the roles that follow it
 * stay as they are.
 */
@Component
@RequiredArgsConstructor
public class LinkedMembers implements FactSource {
	/**
	 * The fact, whose value is the target.
	 */
	public static final String FACT = "links:linked";

	private final @NotNull Facts facts;
	private final @NotNull HomeGuild home;
	private final @NotNull Map<LinkTarget, Map<Long, Set<String>>> links = new ConcurrentHashMap<>();

	@Override
	public @NotNull String fact() {
		return FACT;
	}

	@Override
	public void forget(long member) {
		links.values().forEach(linked -> linked.remove(member));
	}

	/**
	 * @param target a target
	 * @return whether all its links were told since Yui started
	 */
	public boolean isKnown(@NotNull LinkTarget target) {
		return links.containsKey(target);
	}

	/**
	 * @param target a target
	 * @param member a member
	 * @return whether the member is known to have an account of it; false while it is not {@link #isKnown known}
	 */
	public boolean isLinked(@NotNull LinkTarget target, long member) {
		return links.getOrDefault(target, Map.of()).containsKey(member);
	}

	/**
	 * @param target a target
	 * @param member a member
	 * @return whether the member has an account of it; empty until its links were told
	 */
	public @NotNull Optional<Boolean> find(@NotNull LinkTarget target, long member) {
		return isKnown(target) ? Optional.of(isLinked(target, member)) : Optional.empty();
	}

	/**
	 * Takes one new link, once the target's others are known.
	 */
	void add(@NotNull LinkTarget target, long member, @NotNull String account) {
		Map<Long, Set<String>> linked = links.get(target);
		if (linked == null) return;

		linked.computeIfAbsent(member, user -> ConcurrentHashMap.newKeySet()).add(account);
		facts.changed(member, this);
	}

	/**
	 * Takes away one link; the member counts as linked while another account is.
	 */
	void remove(@NotNull LinkTarget target, long member, @NotNull String account) {
		Map<Long, Set<String>> linked = links.get(target);
		if (linked == null) return;

		linked.computeIfPresent(member, (user, accounts) -> {
			accounts.remove(account);
			return accounts.isEmpty() ? null : accounts;
		});
		facts.changed(member, this);
	}

	/**
	 * Takes every link of a target in place of what was known, and announces each member for whom that changes the answer:
	 * everyone the first time, since before nobody could tell.
	 */
	void replace(@NotNull LinkTarget target, @NotNull Map<Long, Set<String>> all) {
		Map<Long, Set<String>> linked = new ConcurrentHashMap<>();
		all.forEach((member, accounts) -> {
			if (accounts.isEmpty()) return;

			Set<String> own = ConcurrentHashMap.newKeySet();
			own.addAll(accounts);
			linked.put(member, own);
		});

		Map<Long, Set<String>> before = links.put(target, linked);
		Guild guild = home.guild();
		if (guild == null) return;

		guild.getMembers().stream()
				.map(Member::getIdLong)
				.filter(member -> before == null || before.containsKey(member) != linked.containsKey(member))
				.forEach(member -> facts.changed(member, this));
	}
}
