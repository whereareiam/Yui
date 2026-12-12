package me.whereareiam.yui.tickets.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.tickets.open.TicketOpener;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * {@code /ticket}: opens the dialog of a new ticket, with the topic suggested where it is used.
 */
@Component
@RequiredArgsConstructor
public class TicketCommand {
	private final @NotNull TicketOpener opener;

	@Definition("ticket")
	@Command("ticket")
	public void onCommand(@NotNull Interaction interaction) {
		opener.open(Objects.requireNonNull(interaction.getReplyCallback(), "replyCallback"), interaction.getFluctlight(), null);
	}
}
