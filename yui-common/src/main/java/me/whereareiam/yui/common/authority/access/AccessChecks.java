package me.whereareiam.yui.common.authority.access;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.common.authority.AuthorityProvider;
import me.whereareiam.yui.common.authority.access.plan.AccessPlan;
import me.whereareiam.yui.common.authority.access.plan.Overwrite;
import me.whereareiam.yui.common.authority.access.plan.RoleEntries;
import me.whereareiam.yui.common.authority.access.plan.Wanted;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.attribute.IPermissionContainer;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Checks members against the entries of kept channels: one member on every channel, or every member on one channel.
 * Who passes is found without waiting, through {@link RequirementChecks}; the plan is then made and carried out on
 * Authority's thread, against the overwrites the channel has at that moment. Checks whose conditions answer at once,
 * as Yui's do, are written in the order they were asked for. The entries roles stand for are written as the roles'
 * overwrites ({@link RoleEntries}), and a member who passes gets an overwrite of their own only where those roles do
 * not let them in. A private thread is checked by who is in it rather than by overwrites, and lets in only the members
 * an entry gives a level that writes in threads.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class AccessChecks {
	private final Set<Long> queued = ConcurrentHashMap.newKeySet();
	private final @NotNull HomeGuild home;
	private final @NotNull AuthorityProvider authority;
	private final @NotNull RequirementChecks checks;
	private final @NotNull KeptChannels kept;
	private final @NotNull ChannelState state;
	private final @NotNull AccessWriter writer;
	private final @NotNull AuthorityWorker worker;

	/**
	 * Checks one member on every kept channel.
	 */
	void member(long member) {
		Guild guild = home.guild();
		Member found = guild == null ? null : guild.getMemberById(member);
		if (found == null || found.getUser().isBot()) return;

		kept.all().forEach(channel -> logged("check member " + member + " on " + channel, checkMember(guild, channel, found)));
	}

	/**
	 * Checks every member on one kept channel. Discord reports each overwrite of a change on its own, so a check already
	 * waiting for the channel covers the rest.
	 */
	void channel(long channel) {
		if (!queued.add(channel)) return;

		CompletableFuture<Void> check = check(channel, Set::of, () -> queued.remove(channel));
		logged("check channel " + channel, check.whenComplete((done, failure) -> queued.remove(channel)));
	}

	/**
	 * Checks every member on every kept channel.
	 */
	void all() {
		kept.all().forEach(channel -> logged("check channel " + channel, check(channel, Set::of, () -> {})));
	}

	/**
	 * Checks every member on one kept channel after a change a member chose: whoever loses access loses it at once.
	 */
	void chosen(long channel) {
		logged("check channel " + channel + " after a chosen change", check(channel, this::everyMember, () -> {}));
	}

	/**
	 * Takes the access an operator confirmed taking, from members who still do not pass.
	 */
	void confirmed(long channel, @NotNull Set<Long> members) {
		logged("take confirmed access on " + channel, check(channel, () -> members, () -> {}));
	}

	/**
	 * @return the highest level the channel's entries give the member, empty when none with a level lets them in
	 */
	@NotNull CompletableFuture<Optional<AccessLevel>> level(long channel, long member) {
		Guild guild = home.guild();
		KeptChannels.Kept entry = kept.get(channel).orElse(null);
		Member found = guild == null ? null : guild.getMemberById(member);
		if (entry == null || found == null) return CompletableFuture.completedFuture(Optional.empty());

		return matched(entry, found).thenApply(indices -> indices.stream()
				.map(index -> entry.getEntries().get(index).getLevel())
				.filter(Objects::nonNull)
				.max(Comparator.naturalOrder()));
	}

	private CompletableFuture<Void> checkMember(Guild guild, long channel, Member member) {
		KeptChannels.Kept entry = kept.get(channel).orElse(null);
		GuildChannel target = target(guild, channel);
		if (entry == null || target == null) return CompletableFuture.completedFuture(null);

		String what = "write member " + member.getIdLong() + " on " + channel;
		RoleEntries byRoles = state.byRoles(guild, entry, target);

		return admission(entry, member, byRoles, target instanceof ThreadChannel).thenCompose(admitted -> worker.submit(what,
				() -> write(guild, channel, entry, new Admissions(member.getIdLong(), admitted.stream().toList(), byRoles))));
	}

	// Finds who passes without waiting; plans and writes on Authority's thread, with the members confirmed then.
	private CompletableFuture<Void> check(long channel, Supplier<Set<Long>> confirmed, Runnable writing) {
		Guild guild = home.guild();
		KeptChannels.Kept entry = kept.get(channel).orElse(null);
		GuildChannel found = guild == null ? null : target(guild, channel);
		if (found == null || entry == null) return CompletableFuture.completedFuture(null);

		long self = guild.getSelfMember().getIdLong();
		List<Member> members = guild.getMembers().stream()
				.filter(member -> member.getIdLong() != self && !member.getUser().isBot())
				.toList();
		RoleEntries byRoles = state.byRoles(guild, entry, found);

		return admissions(entry, members, byRoles, found instanceof ThreadChannel).thenCompose(admitted -> worker.submit(
				"write channel " + channel, () -> {
					writing.run();
					return write(guild, channel, entry, new Admissions(null, admitted, byRoles), confirmed.get());
				}));
	}

	private @Nullable Void write(Guild guild, long channel, KeptChannels.Kept entry, Admissions admissions) {
		return write(guild, channel, entry, admissions, Set.of());
	}

	// Plans against what the channel has now and writes it. A member's check writes their own overwrite and the roles'
	// the entries ask for, and never takes a role's: that changes what every holder sees, which a whole check decides.
	private @Nullable Void write(Guild guild, long channel, KeptChannels.Kept entry, Admissions admissions, Set<Long> confirmed) {
		GuildChannel target = target(guild, channel);
		if (target == null || kept.get(channel).orElse(null) != entry) return null;

		Long member = admissions.member();
		Wanted wanted = admissions.wanted();
		AccessPlan plan = AccessPlan.of(wanted, state.present(guild, target, wanted, id -> member == null || member.equals(id)),
				authority.get().getMassTake(), confirmed);
		writer.apply(guild, target, entry, wanted, plan);

		return null;
	}

	private CompletableFuture<List<Admission>> admissions(KeptChannels.Kept entry, List<Member> members, RoleEntries byRoles,
														  boolean thread) {
		Map<Long, Admission> admitted = new ConcurrentHashMap<>();
		CompletableFuture<?>[] each = members.stream()
				.map(member -> admission(entry, member, byRoles, thread)
						.thenAccept(found -> found.ifPresent(admission -> admitted.put(admission.member(), admission))))
				.toArray(CompletableFuture[]::new);

		return CompletableFuture.allOf(each).thenApply(done -> List.copyOf(admitted.values()));
	}

	// What the entries the member passes give them, in their order; empty when they pass none. In a private thread only
	// a level that writes in threads lets in. A member whose roles let them in needs no overwrite of their own.
	private CompletableFuture<Optional<Admission>> admission(KeptChannels.Kept entry, Member member, RoleEntries byRoles,
															 boolean thread) {
		return matched(entry, member).thenApply(indices -> Overwrite.of(indices.stream().map(entry.getEntries()::get).toList())
				.filter(found -> !thread || found.getAllow().contains(Permission.MESSAGE_SEND_IN_THREADS))
				.map(found -> new Admission(member.getIdLong(), byRoles.covers(indices, held(member)) ? null : found)));
	}

	// The entries with requires the member passes, by their place, in their order.
	private CompletableFuture<List<Integer>> matched(KeptChannels.Kept entry, Member member) {
		List<CompletableFuture<Optional<Integer>>> matched = IntStream.range(0, entry.getEntries().size())
				.filter(index -> !entry.getEntries().get(index).isForEveryone())
				.mapToObj(index -> checks.check(entry.getPlaces().get(index), member).thenApply(verdict -> verdict.passed()
						? Optional.of(index)
						: Optional.<Integer>empty()))
				.toList();

		return CompletableFuture.allOf(matched.toArray(CompletableFuture[]::new))
				.thenApply(done -> matched.stream().map(CompletableFuture::join).flatMap(Optional::stream).toList());
	}

	// Every member, whose loss of access a chosen change confirms: by their own overwrite or by a role's.
	private Set<Long> everyMember() {
		Guild guild = home.guild();

		return guild == null ? Set.of() : guild.getMembers().stream().map(Member::getIdLong).collect(Collectors.toSet());
	}

	private static Set<Long> held(Member member) {
		return member.getRoles().stream().map(Role::getIdLong).collect(Collectors.toSet());
	}

	private static void logged(String what, CompletableFuture<Void> check) {
		check.exceptionally(failure -> {
			log.warn("[Authority] Could not {}: {}", what, failure.getMessage());
			return null;
		});
	}

	// A kept channel Yui can keep: one with overwrites, or a private thread.
	private static @Nullable GuildChannel target(Guild guild, long channel) {
		GuildChannel found = guild.getGuildChannelById(channel);

		return found instanceof IPermissionContainer || found instanceof ThreadChannel ? found : null;
	}

	/**
	 * What a member who passes is let in by: an overwrite of their own, or none when their roles let them in.
	 */
	private record Admission(long member, @Nullable Overwrite overwrite) {
	}

	/**
	 * Who a check found passing, of one member or, without one, of every member, and the entries written by roles.
	 */
	private record Admissions(@Nullable Long member, @NotNull List<Admission> admitted, @NotNull RoleEntries byRoles) {
		// What they pass for; only a check of every member covers the whole channel.
		Wanted wanted() {
			Map<Long, Overwrite> members = new HashMap<>();
			Set<Long> covered = new HashSet<>();
			for (Admission admission : admitted) {
				if (admission.overwrite() == null) covered.add(admission.member());
				else members.put(admission.member(), admission.overwrite());
			}

			return new Wanted(members, covered, byRoles, member == null);
		}
	}
}
