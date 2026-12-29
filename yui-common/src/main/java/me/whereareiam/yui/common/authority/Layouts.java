package me.whereareiam.yui.common.authority;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.channel.model.config.Channels;
import me.whereareiam.yui.common.authority.access.AuthorityWorker;
import me.whereareiam.yui.common.authority.file.RolesProvider;
import me.whereareiam.yui.common.authority.layout.ChannelLayout;
import me.whereareiam.yui.common.authority.layout.DeclaredKey;
import me.whereareiam.yui.common.authority.layout.DeclaredLayout;
import me.whereareiam.yui.common.authority.pending.Pending;
import me.whereareiam.yui.common.authority.pending.PendingQueue;
import me.whereareiam.yui.common.authority.role.RoleLayout;
import me.whereareiam.yui.common.role.RoleConditions;
import me.whereareiam.yui.common.role.RoleKeeper;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Brings Discord's roles and channels in line with {@code roles/} and {@code channels/}, on Authority's thread: the
 * roles first, so the channels' access can stand on them from the first start on, then the channels. Who holds the roles
 * is taken before, so a {@code when} that does not bind changes nothing. What Yui kept that left the files waits for an
 * operator.
 */
@Component
@RequiredArgsConstructor
class Layouts {
	private final @NotNull RolesProvider roles;
	private final @NotNull RoleConditions roleConditions;
	private final @NotNull RoleKeeper roleKeeper;
	private final @NotNull RoleLayout roleLayout;
	private final @NotNull ChannelLayout channelLayout;
	private final @NotNull PendingQueue pending;
	private final @NotNull AuthorityWorker worker;

	/**
	 * @param channels the channels as declared
	 * @return the Discord id of every declared category and channel, by key
	 */
	@NotNull Map<DeclaredKey, Long> apply(@NotNull DeclaredLayout channels) {
		roleConditions.bind(roles.get());
		worker.call("bring the roles in line with roles/", () -> {
			Map<String, Long> kept = roleLayout.apply(roles.get());
			pending.roleDeletions(roleLayout.leftovers(roles.get()).stream().map(Pending.RoleDeletion::new).toList());

			return kept;
		});
		roleKeeper.restoreAll();

		return worker.call("bring the channels in line with channels/", () -> {
			Map<DeclaredKey, Long> made = channelLayout.apply(channels);
			pending.deletions(channelLayout.leftovers(channels).stream().map(Pending.Deletion::new).toList());

			return made;
		});
	}
}
