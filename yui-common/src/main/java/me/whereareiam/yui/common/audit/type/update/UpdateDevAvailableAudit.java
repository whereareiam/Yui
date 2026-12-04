package me.whereareiam.yui.common.audit.type.update;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
 * Audit handler for dev builds that are behind the latest commits.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateDevAvailableAudit {
	private static final AuditMessages.Dev MESSAGES = new GeneratedAuditMessages().update().available().dev();

	private final TextService texts;

	@EventListener
	public void onUpdateAvailableEvent(UpdateAvailableEvent event) {
		if (!event.isDevBuild()) return;

		Integer commitsBehind = event.getCommitsBehind();
		if (commitsBehind == null) {
			log.debug("Skipping dev build audit for {} - missing commitsBehind", event.getComponentId());
			return;
		}

		String name = event.getComponentName();
		Audit.log(AuditCategory.SYSTEM, Constants.AuditEntries.UPDATE_AVAILABLE)
				.withSeverity(AuditSeverity.WARNING)
				.withLocalizedEmbed(locale -> StyleKit.embeds().warning()
						.setTitle(texts.resolve(MESSAGES.title(name), locale))
						.setDescription(texts.resolve(MESSAGES.description(name, event.getLatestVersion(), commitsBehind), locale))
						.addField(texts.resolve(MESSAGES.fields().latest(), locale), event.getLatestVersion(), true)
						.addField(texts.resolve(MESSAGES.fields().current(), locale), event.getCurrentVersion(), true)
						.build())
				.send();
	}
}
