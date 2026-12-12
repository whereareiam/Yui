package me.whereareiam.yui.common.authority.access;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.common.authority.AuthorityProvider;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.channel.attribute.IPermissionContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * as Yui's do, are written in the order they were asked for.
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

	private CompletableFuture<Void> checkMember(Guild guild, long channel, Member member) {
		KeptChannels.Kept entry = kept.get(channel).orElse(null);
		if (entry == null) return CompletableFuture.completedFuture(null);

		return overwrite(entry, member).thenCompose(passes -> worker.submit("write member " + member.getIdLong() + " on " + channel,
				() -> writeMember(guild, channel, entry, member.getIdLong(), passes)));
	}

	private @Nullable Void writeMember(Guild guild, long channel, KeptChannels.Kept entry, long member, Optional<Overwrite> passes) {
		IPermissionContainer container = container(guild, channel);
		if (container == null || kept.get(channel).orElse(null) != entry) return null;

		Map<Long, Overwrite> passing = new HashMap<>();
		passes.ifPresent(overwrite -> passing.put(member, overwrite));
		Map<Long, Overwrite> existing = new HashMap<>();
		existing(container).forEach((id, overwrite) -> {
			if (id == member) existing.put(id, overwrite);
		});
		Set<Long> written = writer.written(channel).contains(member) ? Set.of(member) : Set.of();

		writer.apply(guild, container, entry, AccessPlan.of(passing, existing, written, authority.get().getMassTake(), Set.of()), false);

		return null;
	}

	// Finds who passes without waiting; plans and writes on Authority's thread, with the members confirmed then.
	private CompletableFuture<Void> check(long channel, Supplier<Set<Long>> confirmed, Runnable writing) {
		Guild guild = home.guild();
		KeptChannels.Kept entry = kept.get(channel).orElse(null);
		if (guild == null || entry == null || container(guild, channel) == null) return CompletableFuture.completedFuture(null);

		long self = guild.getSelfMember().getIdLong();
		List<Member> members = guild.getMembers().stream()
				.filter(member -> member.getIdLong() != self && !member.getUser().isBot())
				.toList();

		return passing(entry, members).thenCompose(passing -> worker.submit("write channel " + channel, () -> {
			writing.run();
			IPermissionContainer container = container(guild, channel);
			if (container == null || kept.get(channel).orElse(null) != entry) return null;

			Set<Long> written = writer.written(channel);
			AccessPlan plan = AccessPlan.of(passing, existing(container), written, authority.get().getMassTake(), confirmed.get());
			writer.apply(guild, container, entry, plan, true);
			return null;
		}));
	}

	private CompletableFuture<Map<Long, Overwrite>> passing(KeptChannels.Kept entry, List<Member> members) {
		Map<Long, Overwrite> passing = new ConcurrentHashMap<>();
		CompletableFuture<?>[] each = members.stream()
				.map(member -> overwrite(entry, member)
						.thenAccept(passes -> passes.ifPresent(found -> passing.put(member.getIdLong(), found))))
				.toArray(CompletableFuture[]::new);

		return CompletableFuture.allOf(each).thenApply(done -> passing);
	}

	// The overwrite of the entries the member passes, in their order; empty when they pass none.
	private CompletableFuture<Optional<Overwrite>> overwrite(KeptChannels.Kept entry, Member member) {
		List<CompletableFuture<Optional<AccessEntry>>> matched = IntStream.range(0, entry.getEntries().size())
				.filter(index -> !entry.getEntries().get(index).isForEveryone())
				.mapToObj(index -> checks.check(entry.getPlaces().get(index), member).thenApply(verdict -> verdict.passed()
						? Optional.of(entry.getEntries().get(index))
						: Optional.<AccessEntry>empty()))
				.toList();

		return CompletableFuture.allOf(matched.toArray(CompletableFuture[]::new))
				.thenApply(done -> Overwrite.of(matched.stream().map(CompletableFuture::join).flatMap(Optional::stream).toList()));
	}

	private static void logged(String what, CompletableFuture<Void> check) {
		check.exceptionally(failure -> {
			log.warn("[Authority] Could not {}: {}", what, failure.getMessage());
			return null;
		});
	}

	private static Map<Long, Overwrite> existing(IPermissionContainer container) {
		Map<Long, Overwrite> existing = new HashMap<>();
		for (PermissionOverride override : container.getMemberPermissionOverrides())
			existing.put(override.getIdLong(), new Overwrite(override.getAllowed(), override.getDenied()));

		return existing;
	}

	private static @Nullable IPermissionContainer container(Guild guild, long channel) {
		return guild.getGuildChannelById(channel) instanceof IPermissionContainer container ? container : null;
	}
}
