package me.whereareiam.yui.identica;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.issue.Issue;
import me.whereareiam.yui.api.persistence.MigrationLayout;
import me.whereareiam.yui.common.message.PluginTexts;
import me.whereareiam.yui.identica.message.GeneratedAccountMessages;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IdenticaPluginTest {
	@Test
	void migrations_AreWrittenOnce() {
		MigrationLayout.check("db/migration/" + IdenticaPlugin.ID + "/", Set.of());
	}

	@Test
	void theTexts_AreValid_InEachLanguage() {
		try (PluginTexts texts = new PluginTexts(IdenticaPlugin.ID, IdenticaPlugin.class)) {
			List<Issue> issues = texts.getSemantica().getCatalog().getIssues().stream()
					.filter(issue -> issue.toString().contains("identica"))
					.toList();

			assertEquals(List.of(), issues);

			Message unblock = new GeneratedAccountMessages().button().unblock();
			assertEquals("Entsperren", texts.getTexts().resolve(unblock, DiscordLocale.GERMAN));
			assertEquals("Разблокировать", texts.getTexts().resolve(unblock, DiscordLocale.RUSSIAN));
		}
	}
}
