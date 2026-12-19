package me.whereareiam.yui.common.audit.type.update;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.event.update.UpdateAvailableEvent;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Audit handler for release update notifications.
 */
@Component
@RequiredArgsConstructor
public class UpdateReleaseAvailableAudit {
	private static final AuditMessages.Release MESSAGES = new GeneratedAuditMessages().update().available().release();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull AuditService audit;

	@EventListener
	public void onUpdateAvailableEvent(@NotNull UpdateAvailableEvent event) {
		if (event.isDevBuild()) return;

		String name = event.getComponentName();
		String current = event.getCurrentVersion();
		String latest = event.getLatestVersion();
		audit.embed(AuditCategory.SYSTEM, Constants.AuditEntries.UPDATE_AVAILABLE, locale -> embeds.warning()
				.setTitle(texts.resolve(MESSAGES.title(name), locale))
				.setDescription(texts.resolve(MESSAGES.description(name, current, latest), locale))
				.addField(texts.resolve(MESSAGES.fields().current(), locale), current, true)
				.addField(texts.resolve(MESSAGES.fields().latest(), locale), latest, true)
				.build());
	}
}
