package me.whereareiam.yui.common.authority;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.common.authority.access.AuthorityWorker;
import me.whereareiam.yui.common.authority.access.DefaultChannelAccess;
import me.whereareiam.yui.common.authority.layout.ChannelLayout;
import me.whereareiam.yui.common.authority.layout.DeclaredKey;
import me.whereareiam.yui.common.authority.layout.DeclaredLayout;
import me.whereareiam.yui.common.authority.pending.Pending;
import me.whereareiam.yui.common.authority.pending.PendingQueue;
import me.whereareiam.yui.common.authority.review.Confirmers;
import me.whereareiam.yui.common.config.provider.ChannelsProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;

/**
 * Brings Discord in line with {@code channels.yml}, at startup and again on {@code /reload}: the layout first, then every
 * declared channel's access, then a check of every member at the file's {@code check-every}. A {@code requires:} list
 * that names an unknown condition, or one about an interaction, fails with its path, as a command's does.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class Authority implements Reloadable {
	private final @NotNull ChannelsProvider channels;
	private final @NotNull ChannelLayout layout;
	private final @NotNull DefaultChannelAccess access;
	private final @NotNull PendingQueue pending;
	private final @NotNull Confirmers confirmers;
	private final @NotNull AuthorityWorker worker;
	private final @NotNull Registry<Reloadable> reloadables;
	private volatile @Nullable ScheduledFuture<?> checks;

	@PostConstruct
	void register() {
		reloadables.register(this);
	}

	@Override
	public void reload() {
		apply();
	}

	/**
	 * Brings Discord in line with the file as it was last read.
	 */
	void apply() {
		apply(channels.get());
	}

	/**
	 * Stops checking every member.
	 */
	void stop() {
		ScheduledFuture<?> scheduled = checks;
		if (scheduled != null) scheduled.cancel(false);
	}

	private void apply(Channels file) {
		confirmers.bind(file.getConfirmers());

		DeclaredLayout declared = DeclaredLayout.of(file);
		Map<DeclaredKey, Long> ids = worker.call("bring the channels in line with channels.yml", () -> {
			Map<DeclaredKey, Long> made = layout.apply(declared);
			pending.deletions(layout.leftovers(declared).stream().map(Pending.Deletion::new).toList());

			return made;
		});

		Set<Long> kept = new HashSet<>();
		for (DeclaredLayout.Item item : declared.getItems()) {
			Long id = ids.get(item.getKey());
			if (id == null || item.getAccess() == null) continue;

			access.keep(id, item.getAccessPath(), item.getAccess());
			kept.add(id);
		}
		access.declared().stream().filter(channel -> !kept.contains(channel)).forEach(access::release);
		if (!kept.isEmpty()) log.info("[Authority] Keeping the access of {} channel{}", kept.size(), kept.size() == 1 ? "" : "s");

		ScheduledFuture<?> before = checks;
		if (before != null) before.cancel(false);
		checks = worker.every(file.getCheckEvery(), "check every member", access::checkAll);
	}
}
