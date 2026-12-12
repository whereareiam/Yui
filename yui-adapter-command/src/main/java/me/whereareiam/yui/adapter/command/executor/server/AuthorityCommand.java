package me.whereareiam.yui.adapter.command.executor.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.authority.PendingChanges;
import me.whereareiam.yui.api.command.Interaction;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * {@code /yui authority pending}: the changes to channels that wait for confirmation, one by one, to confirm, decline or
 * leave for later. Who may decide is {@code authority.yml}'s {@code confirmers}.
 */
@Component
@RequiredArgsConstructor
public class AuthorityCommand {
	private final @NotNull PendingChanges pending;

	@Definition("authority")
	@Command("authority pending")
	public void onPending(@NotNull Interaction interaction) {
		pending.review(interaction.getReplyCallback(), interaction.getFluctlight());
	}
}
