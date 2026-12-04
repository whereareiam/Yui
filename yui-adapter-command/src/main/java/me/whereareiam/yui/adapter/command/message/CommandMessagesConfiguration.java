package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.yui.api.message.DeclaredTexts;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The texts of Yui's own commands, whose defaults this module's jar carries.
 */
@Configuration
public class CommandMessagesConfiguration {
	@Bean
	public DeclaredTexts commandTexts() {
		return new DeclaredTexts(CommandMessages.class);
	}
}
