package me.whereareiam.yui.common.configuration.jackson;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.audit.model.config.AuditRoute;
import me.whereareiam.yui.api.type.AuditCategory;

/**
 * Turns an entry of {@code audit.yml} into its {@link AuditRoute} and back: {@code off} (which YAML may also read
 * as {@code false}) sends the entry nowhere, a category's camel-case name sends it to that category.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class AuditRouteMapper {
	private static final String OFF = "off";

	static AuditRoute read(String text) {
		if (text.equals(OFF) || text.equals("false")) return new AuditRoute.Off();

		return new AuditRoute.To(AuditCategory.valueOf(CamelCase.toConstant(text)));
	}

	static String write(AuditRoute route) {
		return switch (route) {
			case AuditRoute.Off ignored -> OFF;
			case AuditRoute.To to -> CamelCase.fromConstant(to.category().name());
		};
	}
}
