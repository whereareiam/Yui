package me.whereareiam.yui.common.conversation.closing;

import me.whereareiam.yui.api.deadline.DeadlineAction;
import me.whereareiam.yui.api.deadline.prompt.AnswererCheck;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The deadline actions of a conversation's closing, by id: a close after the idle time, after the lifetime, when it
 * stayed quiet and when its voice channel stood empty, and Keep open on the warning. Their deadlines carry the
 * conversation's channel as their subject. And who may answer its prompts: the people in it when they press.
 */
@Configuration(proxyBeanMethods = false)
public class ConversationDeadlineActions {
	@Bean
	public DeadlineAction conversationIdle(@NotNull ConversationClosing closing) {
		return DeadlineAction.of(ConversationClosing.IDLE, deadline -> closing.passed(deadline, ConversationClosedEvent.Reason.IDLE));
	}

	@Bean
	public DeadlineAction conversationOpenTooLong(@NotNull ConversationClosing closing) {
		return DeadlineAction.of(ConversationClosing.OPEN_TOO_LONG,
				deadline -> closing.passed(deadline, ConversationClosedEvent.Reason.OPEN_TOO_LONG));
	}

	@Bean
	public DeadlineAction conversationQuiet(@NotNull ConversationClosing closing) {
		return DeadlineAction.of(ConversationClosing.QUIET, deadline -> closing.passed(deadline, ConversationClosedEvent.Reason.QUIET));
	}

	@Bean
	public DeadlineAction conversationNobodyPresent(@NotNull ConversationClosing closing) {
		return DeadlineAction.of(ConversationClosing.NOBODY_PRESENT,
				deadline -> closing.passed(deadline, ConversationClosedEvent.Reason.NOBODY_PRESENT));
	}

	@Bean
	public DeadlineAction conversationKeepOpen(@NotNull ConversationClosing closing) {
		return DeadlineAction.of(ConversationClosing.KEEP_OPEN, closing::keptOpen);
	}

	@Bean
	public AnswererCheck conversationMembers(@NotNull ConversationClosing closing) {
		return AnswererCheck.of(ConversationClosing.MEMBERS, closing::isIn);
	}
}
