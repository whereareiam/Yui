package me.whereareiam.yui.assistant.conversation.spending;

import dev.langchain4j.exception.LangChain4jException;
import dev.langchain4j.model.anthropic.AnthropicTokenUsage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Delegate;
import me.whereareiam.parley.ChatProtocol;
import me.whereareiam.parley.model.provider.ProviderSettings;
import me.whereareiam.parley.model.provider.Thinking;
import org.jetbrains.annotations.NotNull;

/**
 * A chat protocol whose requests count towards a {@link Budget}, those tokens too that the Claude API reads from or writes
 * to its cache and reports beside the input.
 */
@RequiredArgsConstructor
public final class CountedChat implements ChatProtocol {
	@Delegate(excludes = Built.class)
	private final @NotNull ChatProtocol protocol;
	private final @NotNull Budget budget;

	@Override
	public @NotNull ChatModel model(@NotNull ProviderSettings provider, @NotNull String model, @NotNull Thinking thinking) {
		ChatModel built = protocol.model(provider, model, thinking);

		return new ChatModel() {
			@Override
			public ChatResponse chat(ChatRequest request) {
				try (Budget.Request counted = budget.request(model)) {
					ChatResponse response = asked(built, request, counted);
					count(counted, response.tokenUsage());

					return response;
				}
			}
		};
	}

	private static ChatResponse asked(ChatModel built, ChatRequest request, Budget.Request counted) {
		try {
			return built.chat(request);
		} catch (LangChain4jException failure) {
			counted.fail(failure);
			throw failure;
		}
	}

	private static void count(Budget.Request counted, TokenUsage usage) {
		if (usage == null) return;

		counted.spend("input", number(usage.inputTokenCount()));
		counted.spend("output", number(usage.outputTokenCount()));
		if (usage instanceof AnthropicTokenUsage claude) {
			counted.spend("cache written", number(claude.cacheCreationInputTokens()));
			counted.spend("cache read", number(claude.cacheReadInputTokens()));
		}
	}

	private static long number(Integer tokens) {
		return tokens == null ? 0 : tokens;
	}

	private interface Built {
		ChatModel model(ProviderSettings provider, String model, Thinking thinking);
	}
}
