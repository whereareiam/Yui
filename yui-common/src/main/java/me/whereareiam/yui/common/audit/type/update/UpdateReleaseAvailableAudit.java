package me.whereareiam.yui.common.audit.type.update;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.event.update.UpdateAvailableEvent;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.type.audit.AuditCategory;
import me.whereareiam.yui.api.type.audit.AuditSeverity;
import me.whereareiam.yui.api.util.Audit;
import me.whereareiam.yui.api.util.style.StyleKit;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Audit handler for release update notifications.
 */
@Component
@RequiredArgsConstructor
public class UpdateReleaseAvailableAudit {
	private static final AuditMessages.Release MESSAGES = new GeneratedAuditMessages().update().available().release();

	private final TextService texts;

	@EventListener
	public void onUpdateAvailableEvent(UpdateAvailableEvent event) {
		if (event.isDevBuild()) return;

		String name = event.getComponentName();
		String current = event.getCurrentVersion();
		String latest = event.getLatestVersion();
		Audit.log(AuditCategory.SYSTEM, Constants.AuditEntries.UPDATE_AVAILABLE)
				.withSeverity(AuditSeverity.WARNING)
				.withLocalizedEmbed(locale -> StyleKit.embeds().warning()
						.setTitle(texts.resolve(MESSAGES.title(name), locale))
						.setDescription(texts.resolve(MESSAGES.description(name, current, latest), locale))
						.addField(texts.resolve(MESSAGES.fields().current(), locale), current, true)
						.addField(texts.resolve(MESSAGES.fields().latest(), locale), latest, true)
						.build())
				.send();
	}
}
