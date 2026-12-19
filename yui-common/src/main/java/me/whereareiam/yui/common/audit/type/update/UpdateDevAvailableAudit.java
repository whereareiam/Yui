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
 * Posts update.available when a newer development build is published than the one Yui or a plugin runs.
 */
@Component
@RequiredArgsConstructor
public class UpdateDevAvailableAudit {
	private static final AuditMessages.Dev MESSAGES = new GeneratedAuditMessages().update().available().dev();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull AuditService audit;

	@EventListener
	public void onUpdateAvailableEvent(@NotNull UpdateAvailableEvent event) {
		if (!event.isDevBuild()) return;

		String name = event.getComponentName();
		audit.embed(AuditCategory.SYSTEM, Constants.AuditEntries.UPDATE_AVAILABLE, locale -> embeds.warning()
				.setTitle(texts.resolve(MESSAGES.title(name), locale))
				.setDescription(texts.resolve(MESSAGES.description(name, event.getLatestVersion()), locale))
				.addField(texts.resolve(MESSAGES.fields().latest(), locale), event.getLatestVersion(), true)
				.addField(texts.resolve(MESSAGES.fields().current(), locale), event.getCurrentVersion(), true)
				.build());
	}
}
