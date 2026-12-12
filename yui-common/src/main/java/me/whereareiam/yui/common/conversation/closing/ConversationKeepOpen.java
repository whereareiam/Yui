package me.whereareiam.yui.common.conversation.closing;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.common.conversation.ConversationLedger;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Keep open on a close warning: the conversation stays open as if someone had written in it, and the warning goes.
 */
@Component
@RequiredArgsConstructor
public class ConversationKeepOpen {
	private final @NotNull ConversationLedger ledger;
	private final @NotNull ConversationClosing closing;

	@ComponentListener(ConversationWarning.KEEP_OPEN)
	public void onKeepOpen(@NotNull ButtonInteractionEvent event) {
		event.deferEdit().queue();
		ledger.byChannel(event.getChannel().getIdLong()).ifPresent(closing::touched);
	}
}
