package me.whereareiam.yui.common.authority.access;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.common.authority.AuthorityProvider;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.ThreadMember;
import net.dv8tion.jda.api.entities.channel.attribute.IPermissionContainer;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/**
 * Checks members against the entries of kept channels: one member on every channel, or every member on one channel.
 * Who passes is found without waiting, through {@link RequirementChecks}; the plan is then made and carried out on
 * Authority's thread, against the overwrites the channel has at that moment. Checks whose conditions answer at once,
 * as Yui's do, are written in the order they were asked for. A private thread is checked by who is in it rather than by
 * overwrites, and lets in only the members an entry gives a level that writes in threads.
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
		logged("check channel " + channel + " after a chosen change", check(channel, () -> writer.written(channel), () -> {}));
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

		return matched(entry, found).thenApply(entries -> entries.stream()
				.map(AccessEntry::getLevel)
				.filter(Objects::nonNull)
				.max(Comparator.naturalOrder()));
	}

	private CompletableFuture<Void> checkMember(Guild guild, long channel, Member member) {
		KeptChannels.Kept entry = kept.get(channel).orElse(null);
		GuildChannel target = target(guild, channel);
		if (entry == null || target == null) return CompletableFuture.completedFuture(null);

		String what = "write member " + member.getIdLong() + " on " + channel;

		return overwrite(entry, member, target instanceof ThreadChannel).thenCompose(passes -> worker.submit(what,
				() -> writeMember(guild, channel, entry, member.getIdLong(), passes)));
	}

	private @Nullable Void writeMember(Guild guild, long channel, KeptChannels.Kept entry, long member, Optional<Overwrite> passes) {
		GuildChannel target = target(guild, channel);
		if (target == null || kept.get(channel).orElse(null) != entry) return null;

		Map<Long, Overwrite> passing = new HashMap<>();
		passes.ifPresent(overwrite -> passing.put(member, overwrite));
		Map<Long, Overwrite> existing = new HashMap<>();
		existing(target, passing).forEach((id, overwrite) -> {
			if (id == member) existing.put(id, overwrite);
		});
		Set<Long> written = writer.written(channel).contains(member) ? Set.of(member) : Set.of();

		writer.apply(guild, target, entry, AccessPlan.of(passing, existing, written, authority.get().getMassTake(), Set.of()), false);

		return null;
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

		boolean thread = found instanceof ThreadChannel;

		return passing(entry, members, thread).thenCompose(passing -> worker.submit("write channel " + channel, () -> {
			writing.run();
			GuildChannel target = target(guild, channel);
			if (target == null || kept.get(channel).orElse(null) != entry) return null;

			Set<Long> written = writer.written(channel);
			AccessPlan plan = AccessPlan.of(passing, existing(target, passing), written, authority.get().getMassTake(), confirmed.get());
			writer.apply(guild, target, entry, plan, true);
			return null;
		}));
	}

	private CompletableFuture<Map<Long, Overwrite>> passing(KeptChannels.Kept entry, List<Member> members, boolean thread) {
		Map<Long, Overwrite> passing = new ConcurrentHashMap<>();
		CompletableFuture<?>[] each = members.stream()
				.map(member -> overwrite(entry, member, thread)
						.thenAccept(passes -> passes.ifPresent(found -> passing.put(member.getIdLong(), found))))
				.toArray(CompletableFuture[]::new);

		return CompletableFuture.allOf(each).thenApply(done -> passing);
	}

	// The overwrite of the entries the member passes, in their order; empty when they pass none. In a private thread only
	// a level that writes in threads lets in.
	private CompletableFuture<Optional<Overwrite>> overwrite(KeptChannels.Kept entry, Member member, boolean thread) {
		return matched(entry, member).thenApply(entries -> Overwrite.of(entries)
				.filter(found -> !thread || found.getAllow().contains(Permission.MESSAGE_SEND_IN_THREADS)));
	}

	// The entries with requires the member passes, in their order.
	private CompletableFuture<List<AccessEntry>> matched(KeptChannels.Kept entry, Member member) {
		List<CompletableFuture<Optional<AccessEntry>>> matched = IntStream.range(0, entry.getEntries().size())
				.filter(index -> !entry.getEntries().get(index).isForEveryone())
				.mapToObj(index -> checks.check(entry.getPlaces().get(index), member).thenApply(verdict -> verdict.passed()
						? Optional.of(entry.getEntries().get(index))
						: Optional.<AccessEntry>empty()))
				.toList();

		return CompletableFuture.allOf(matched.toArray(CompletableFuture[]::new))
				.thenApply(done -> matched.stream().map(CompletableFuture::join).flatMap(Optional::stream).toList());
	}

	private static void logged(String what, CompletableFuture<Void> check) {
		check.exceptionally(failure -> {
			log.warn("[Authority] Could not {}: {}", what, failure.getMessage());
			return null;
		});
	}

	// What each member has on the channel now: their overwrite, or in a private thread being in it, which counts as
	// having what they should have.
	private static Map<Long, Overwrite> existing(GuildChannel target, Map<Long, Overwrite> passing) {
		Map<Long, Overwrite> existing = new HashMap<>();
		if (target instanceof ThreadChannel thread) {
			for (ThreadMember member : thread.retrieveThreadMembers().complete())
				existing.put(member.getIdLong(), passing.getOrDefault(member.getIdLong(), Overwrite.NONE));

			return existing;
		}

		if (target instanceof IPermissionContainer container)
			for (PermissionOverride override : container.getMemberPermissionOverrides())
				existing.put(override.getIdLong(), new Overwrite(override.getAllowed(), override.getDenied()));

		return existing;
	}

	// A kept channel Yui can keep: one with overwrites, or a private thread.
	private static @Nullable GuildChannel target(Guild guild, long channel) {
		GuildChannel found = guild.getGuildChannelById(channel);

		return found instanceof IPermissionContainer || found instanceof ThreadChannel ? found : null;
	}
}
