package me.whereareiam.yui.common.audit.config;

import me.whereareiam.yui.api.audit.model.config.AuditTrail;
import me.whereareiam.yui.common.configuration.DefaultConfigProvider;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

/**
 * Reads {@code audit.yml}. Without a file no category has a channel, and nothing is posted.
 */
@Component
@DependsOn("atlasProvider")
public class AuditTrailProvider extends DefaultConfigProvider<AuditTrail> {
	@Override
	protected AuditTrail load() {
		return read("audit", new AuditTrail());
	}

	@Override
	public Class<AuditTrail> getObjectType() {
		return AuditTrail.class;
	}
}
