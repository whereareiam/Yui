package me.whereareiam.yui.assistant.behaviour;

import me.whereareiam.parley.feature.trigger.conditia.type.MentionCondition;
import me.whereareiam.parley.feature.trigger.conditia.type.PatternCondition;
import me.whereareiam.parley.feature.trigger.conditia.type.QuietCondition;
import me.whereareiam.parley.feature.trigger.conditia.type.ReplyCondition;
import me.whereareiam.parley.feature.trigger.conditia.type.WordsCondition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Parley's trigger conditions as the plugin's own, so an agent's {@code triggers} write them with the plugin's id:
 * {@code assistant:words}, {@code assistant:pattern}, {@code assistant:mention}, {@code assistant:reply} and
 * {@code assistant:quiet}, beside Yui's conditions about the member who wrote.
 */
@Configuration
public class TriggerConditions {
	@Bean
	WordsCondition wordsCondition() {
		return new WordsCondition();
	}

	@Bean
	PatternCondition patternCondition() {
		return new PatternCondition();
	}

	@Bean
	MentionCondition mentionCondition() {
		return new MentionCondition();
	}

	@Bean
	ReplyCondition replyCondition() {
		return new ReplyCondition();
	}

	@Bean
	QuietCondition quietCondition() {
		return new QuietCondition();
	}
}
