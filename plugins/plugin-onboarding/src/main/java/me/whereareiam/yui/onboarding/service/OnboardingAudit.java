package me.whereareiam.yui.onboarding.service;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.type.audit.AuditCategory;
import me.whereareiam.yui.api.util.Audit;
import me.whereareiam.yui.api.util.style.StyleKit;
import me.whereareiam.yui.onboarding.message.AuditMessages;
import me.whereareiam.yui.onboarding.message.GeneratedAuditMessages;
import net.dv8tion.jda.api.EmbedBuilder;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * Posts onboarding's audit entries ({@code onboarding.started} and the others) in the members category, with
 * the texts of {@code messages/<locale>/audit.yml}.
 */
@Component
@RequiredArgsConstructor
public class OnboardingAudit {
	private static final AuditMessages MESSAGES = new GeneratedAuditMessages();

	private final TextService texts;

	/**
	 * Onboarding's audit entries, each with the embed kind it is posted in.
	 */
	@Getter
	@RequiredArgsConstructor
	public enum Entry {
		STARTED("started", () -> StyleKit.embeds().info()),
		COMPLETED("completed", () -> StyleKit.embeds().success()),
		FAILED("failed", () -> StyleKit.embeds().error()),
		ABANDONED("abandoned", () -> StyleKit.embeds().warning()),
		TIMEOUT("timeout", () -> StyleKit.embeds().warning());

		private final String name;
		private final Supplier<EmbedBuilder> kind;

		/**
		 * @return the entry's name in {@code audit.yml}, such as {@code onboarding.started}
		 */
		public String entry() {
			return "onboarding." + name;
		}

		/**
		 * @return the entry's texts in {@code audit.yml}
		 */
		public AuditMessages.Entry texts(AuditMessages messages) {
			return switch (this) {
				case STARTED -> messages.started();
				case COMPLETED -> messages.completed();
				case FAILED -> messages.failed();
				case ABANDONED -> messages.abandoned();
				case TIMEOUT -> messages.timeout();
			};
		}
	}

	public void post(Entry entry, long member) {
		post(entry, member, null);
	}

	public void post(Entry entry, long member, @Nullable Long initiator) {
		AuditMessages.Entry messages = entry.texts(MESSAGES);
		String mention = "<@" + member + ">";
		String initiated = initiator == null ? "none" : "<@" + initiator + ">";
		Audit.log(AuditCategory.MEMBERS, entry.entry())
				.withLocalizedEmbed(locale -> entry.getKind().get()
						.setTitle(texts.resolve(messages.title(), locale))
						.setDescription(texts.resolve(messages.description(mention, initiated), locale))
						.build())
				.send();
	}
}
