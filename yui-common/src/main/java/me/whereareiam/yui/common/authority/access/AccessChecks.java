package me.whereareiam.yui.common.authority.access;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.common.config.provider.ChannelsProvider;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.PermissionOverride;
import net.dv8tion.jda.api.entities.channel.attribute.IPermissionContainer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Checks members against the entries of kept channels, on Authority's thread: one member on every channel, or every
 * member on one channel, and has the writer carry out the plan.
 */
@Component
@RequiredArgsConstructor
class AccessChecks {
	private final Set<Long> queued = ConcurrentHashMap.newKeySet();
	private final @NotNull JDA jda;
	private final @NotNull ObjectProvider<Settings> settings;
	private final @NotNull ChannelsProvider channels;
	private final @NotNull FluctlightService fluctlights;
	private final @NotNull KeptChannels kept;
	private final @NotNull AccessWriter writer;
	private final @NotNull AuthorityWorker worker;

	/**
	 * Checks one member on every kept channel.
	 */
	void member(long member) {
		worker.run("check member " + member, () -> {
			Guild guild = guild();
			Member found = guild == null ? null : guild.getMemberById(member);
			if (found == null || found.getUser().isBot()) return;

			Optional<Actor> actor = actor(found);
			for (long channel : kept.all()) checkMember(guild, channel, member, actor);
		});
	}

	/**
	 * Checks every member on one kept channel. Discord reports each overwrite of a change on its own, so a check already
	 * waiting for the channel covers the rest.
	 */
	void channel(long channel) {
		if (!queued.add(channel)) return;

		worker.run("check channel " + channel, () -> {
			queued.remove(channel);
			check(channel, Set.of());
		});
	}

	/**
	 * Checks every member on every kept channel.
	 */
	void all() {
		worker.run("check every channel", () -> kept.all().forEach(channel -> check(channel, Set.of())));
	}

	/**
	 * Checks every member on one kept channel after a change a member chose: whoever loses access loses it at once.
	 */
	void chosen(long channel) {
		worker.run("check channel " + channel + " after a chosen change", () -> check(channel, writer.written(channel)));
	}

	/**
	 * Takes the access an operator confirmed taking, from members who still do not pass.
	 */
	void confirmed(long channel, @NotNull Set<Long> members) {
		worker.run("take confirmed access on " + channel, () -> check(channel, members));
	}

	private void checkMember(Guild guild, long channel, long member, Optional<Actor> actor) {
		KeptChannels.Kept entry = kept.get(channel).orElse(null);
		IPermissionContainer container = container(guild, channel);
		if (entry == null || container == null) return;

		Map<Long, Overwrite> passing = new HashMap<>();
		actor.flatMap(present -> overwrite(entry, present)).ifPresent(overwrite -> passing.put(member, overwrite));
		Map<Long, Overwrite> existing = new HashMap<>();
		existing(container).forEach((id, overwrite) -> {
			if (id == member) existing.put(id, overwrite);
		});
		Set<Long> written = writer.written(channel).contains(member) ? Set.of(member) : Set.of();

		AccessPlan plan = AccessPlan.of(passing, existing, written, channels.get().getMassTake(), Set.of());
		writer.apply(guild, container, entry, plan, false);
	}

	private void check(long channel, Set<Long> confirmed) {
		Guild guild = guild();
		KeptChannels.Kept entry = kept.get(channel).orElse(null);
		IPermissionContainer container = guild == null ? null : container(guild, channel);
		if (entry == null || container == null) return;

		Map<Long, Overwrite> passing = new HashMap<>();
		long self = guild.getSelfMember().getIdLong();
		for (Member member : guild.getMembers()) {
			if (member.getIdLong() == self || member.getUser().isBot()) continue;

			actor(member).flatMap(actor -> overwrite(entry, actor)).ifPresent(overwrite -> passing.put(member.getIdLong(), overwrite));
		}

		AccessPlan plan = AccessPlan.of(passing, existing(container), writer.written(channel), channels.get().getMassTake(), confirmed);
		writer.apply(guild, container, entry, plan, true);
	}

	private static Optional<Overwrite> overwrite(KeptChannels.Kept entry, Actor actor) {
		List<AccessEntry> matched = new ArrayList<>();
		Situation situation = Situation.of(PermissionParts.ACTOR, actor);
		for (int index = 0; index < entry.getEntries().size(); index++) {
			if (entry.getEntries().get(index).isForEveryone()) continue;

			boolean passes = entry.getPlaces().get(index).check(situation).toCompletableFuture().join().passed();
			if (passes) matched.add(entry.getEntries().get(index));
		}

		return Overwrite.of(matched);
	}

	private Optional<Actor> actor(Member member) {
		return fluctlights.get(member.getIdLong()).map(found -> new Actor(member.getUser(), member, found));
	}

	private static Map<Long, Overwrite> existing(IPermissionContainer container) {
		Map<Long, Overwrite> existing = new HashMap<>();
		for (PermissionOverride override : container.getMemberPermissionOverrides())
			existing.put(override.getIdLong(), new Overwrite(override.getAllowed(), override.getDenied()));

		return existing;
	}

	private @Nullable Guild guild() {
		String id = settings.getObject().getGuild();
		return id == null ? null : jda.getGuildById(id);
	}

	private static @Nullable IPermissionContainer container(Guild guild, long channel) {
		return guild.getGuildChannelById(channel) instanceof IPermissionContainer container ? container : null;
	}
}
