package me.whereareiam.yui.links;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.issue.Issue;
import me.whereareiam.yui.common.message.PluginTexts;
import me.whereareiam.yui.links.condition.GeneratedConditionMessages;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LinksTest {
	@Test
	void theTexts_AreValid_InEachLanguage() {
		try (PluginTexts texts = new PluginTexts(Links.ID, Links.class)) {
			List<Issue> issues = texts.getSemantica().getCatalog().getIssues().stream()
					.filter(issue -> issue.toString().contains("links"))
					.toList();

			assertEquals(List.of(), issues);
			Message refused = new GeneratedConditionMessages().linked().notLinked();
			assertEquals("Verknüpfe zuerst deinen Account.", texts.getTexts().resolve(refused, DiscordLocale.GERMAN));
			assertEquals("Сначала привяжи свой аккаунт.", texts.getTexts().resolve(refused, DiscordLocale.RUSSIAN));
		}
	}
}
