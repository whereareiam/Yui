package me.whereareiam.yui.assistant.model.config;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code settings.yml}: the providers, the chains of their models that agents ask, the judges that decide what an
 * agent answers of the messages that did not trigger it, and how long failures are skipped. Without providers no agent answers.
 *
 * <pre>{@code
 * providers:
 *   claude:
 *     protocol: anthropic
 *     key: "${CLAUDE_KEY}"
 * chains:
 *   smart: [claude/claude-opus-5-5, willow/gpt-6.2-sol]
 * }</pre>
 */
@Getter
@Setter
public class AssistantSettings {
	private @NotNull Map<String, ProviderEntry> providers = new HashMap<>();

	/**
	 * The chains by name, each its models written {@code provider/model}, first asked first.
	 */
	private @NotNull Map<String, List<String>> chains = new HashMap<>();

	/**
	 * The judges by name, which a chat agent's {@code listen-judge} and a help agent's {@code request-judge} name.
	 */
	private @NotNull Map<String, JudgeEntry> judges = new HashMap<>();

	private @NotNull HealthEntry health = new HealthEntry();
}
