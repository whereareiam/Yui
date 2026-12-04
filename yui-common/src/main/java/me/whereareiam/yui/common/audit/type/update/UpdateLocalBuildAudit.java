package me.whereareiam.yui.common.audit.type.update;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.event.update.UpdateLocalNotificationEvent;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.common.message.AuditMessages;
import me.whereareiam.yui.common.message.GeneratedAuditMessages;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Posts {@code update.local-build} (category system) as a warning when the updater finds that Yui or a plugin runs
 * from a local development build, which no release can be compared with.
 */
@Component
@RequiredArgsConstructor
public class UpdateLocalBuildAudit {
	private static final AuditMessages.LocalBuild MESSAGES = new GeneratedAuditMessages().update().localBuild();

	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull AuditService audit;

	@EventListener
	public void onLocalBuild(@NotNull UpdateLocalNotificationEvent event) {
		String name = event.getComponentName();
		audit.embed(AuditCategory.SYSTEM, Constants.AuditEntries.UPDATE_LOCAL_BUILD, locale -> embeds.warning()
				.setTitle(texts.resolve(MESSAGES.title(name), locale))
				.setDescription(texts.resolve(MESSAGES.description(name), locale))
				.build());
	}
}
