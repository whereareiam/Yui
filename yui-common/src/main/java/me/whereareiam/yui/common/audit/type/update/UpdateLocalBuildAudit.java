package me.whereareiam.yui.common.audit.type.update;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.event.update.UpdateLocalNotificationEvent;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.type.audit.AuditCategory;
import me.whereareiam.yui.api.type.audit.AuditSeverity;
import me.whereareiam.yui.api.util.Audit;
import me.whereareiam.yui.api.util.style.StyleKit;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UpdateLocalBuildAudit {
	private static final AuditMessages.LocalBuild MESSAGES = new GeneratedAuditMessages().update().localBuild();

	private final TextService texts;

	@EventListener
	public void onLocalBuild(UpdateLocalNotificationEvent event) {
		String name = event.getComponentName();
		Audit.log(AuditCategory.SYSTEM, Constants.AuditEntries.UPDATE_LOCAL_BUILD)
				.withSeverity(AuditSeverity.WARNING)
				.withLocalizedEmbed(locale -> StyleKit.embeds().warning()
						.setTitle(texts.resolve(MESSAGES.title(name), locale))
						.setDescription(texts.resolve(MESSAGES.description(name), locale))
						.build())
				.send();
	}
}
