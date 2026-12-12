package me.whereareiam.yui.assistant.model.config.agent;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.conditia.model.Requirements;
import org.jetbrains.annotations.NotNull;

/**
 * A situational piece of an agent's behaviour: a paragraph that joins its instructions while the conditions hold,
 * about the message ({@code assistant:words}, ...), its author ({@code role}, {@code joined}, ...) or the time.
 *
 * <pre>{@code
 * - when: [time: {from: "23:00", to: "06:00"}]
 *   say: "It is late; you are a little sleepy and soft-spoken."
 * }</pre>
 */
@Getter
@Setter
public class PieceEntry {
	private @NotNull Requirements when = Requirements.none();
	private @NotNull String say = "";
}
