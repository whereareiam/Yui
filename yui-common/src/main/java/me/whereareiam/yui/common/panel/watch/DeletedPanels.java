package me.whereareiam.yui.common.panel.watch;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.common.panel.DefaultPanelService;
import me.whereareiam.yui.common.panel.PanelPublisher;
import net.dv8tion.jda.api.events.message.MessageBulkDeleteEvent;
import net.dv8tion.jda.api.events.message.MessageDeleteEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Posts a kept panel again when someone deletes its message, one by one or among many. Yui forgets a message before it
 * deletes one itself, so its own deletions are not taken for these.
 */
@Component
@RequiredArgsConstructor
class DeletedPanels extends ListenerAdapter {
	private final @NotNull DefaultPanelService panels;
	private final @NotNull PanelPublisher publisher;

	@Override
	public void onMessageDelete(@NotNull MessageDeleteEvent event) {
		deleted(event.getMessageIdLong());
	}

	@Override
	public void onMessageBulkDelete(@NotNull MessageBulkDeleteEvent event) {
		event.getMessageIds().stream().mapToLong(Long::parseLong).forEach(this::deleted);
	}

	private void deleted(long message) {
		panels.byMessage(message).ifPresent(publisher::deleted);
	}
}
