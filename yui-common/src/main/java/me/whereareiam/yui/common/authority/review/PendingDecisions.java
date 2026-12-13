package me.whereareiam.yui.common.authority.review;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.common.authority.access.AuthorityWorker;
import me.whereareiam.yui.common.authority.access.DefaultChannelAccess;
import me.whereareiam.yui.common.authority.layout.AuthorityAudit;
import me.whereareiam.yui.common.authority.layout.ChannelLayout;
import me.whereareiam.yui.common.authority.pending.Pending;
import me.whereareiam.yui.common.authority.pending.PendingLines;
import me.whereareiam.yui.common.authority.pending.PendingQueue;
import me.whereareiam.yui.common.authority.role.RoleLayout;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Carries out what an operator decided about waiting changes, on Authority's thread. A change that stopped waiting since
 * it was shown, or changed, is skipped.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class PendingDecisions {
	private final @NotNull PendingQueue pending;
	private final @NotNull ChannelLayout layout;
	private final @NotNull RoleLayout roles;
	private final @NotNull DefaultChannelAccess access;
	private final @NotNull AuthorityWorker worker;
	private final @NotNull AuthorityAudit audit;
	private final @NotNull PendingLines lines;
	private final @NotNull ObjectProvider<Settings> settings;

	/**
	 * @param decisions what was decided, by change
	 * @param confirmer who decided, as the audit trail names them
	 * @return completes with how many decisions were carried out
	 */
	@NotNull CompletableFuture<Integer> apply(@NotNull Map<Pending, Decision> decisions, @NotNull String confirmer) {
		return worker.submit("apply the decisions of " + confirmer, () -> {
			int count = 0;
			for (Map.Entry<Pending, Decision> decision : decisions.entrySet()) {
				if (decision.getValue() == Decision.LATER || !pending.waits(decision.getKey())) continue;

				apply(decision.getKey(), decision.getValue(), confirmer);
				count++;
			}

			return count;
		});
	}

	private void apply(Pending change, Decision decision, String confirmer) {
		switch (change) {
			case Pending.Deletion deletion -> {
				access.forget(deletion.getId());
				if (decision == Decision.CONFIRM) layout.delete(deletion.getLeftover(), confirmer);
				else layout.letGo(deletion.getLeftover());
				pending.forget(deletion.getId());
			}
			case Pending.RoleDeletion deletion -> {
				if (decision == Decision.CONFIRM) roles.delete(deletion.getLeftover(), confirmer);
				else roles.letGo(deletion.getLeftover());
				pending.forget(deletion.getId());
			}
			case Pending.Take take -> {
				if (decision == Decision.CONFIRM) access.confirmTake(take.getChannel(), take.getMembers());
				else access.declineTake(take.getChannel(), take.getMembers(), take.getRoles());
			}
		}

		if (decision == Decision.DECLINE) audit.declined(lines.line(change, settings.getObject().getLocale()), confirmer);
		log.info("[Authority] {} {}: {}", confirmer, decision.getValue(), lines.line(change, DiscordLocale.ENGLISH_US));
	}
}
