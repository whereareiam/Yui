package me.whereareiam.yui.common.conversation.open;

import me.whereareiam.yui.api.type.ConversationType;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The opener of each type of conversation.
 */
@Component
public class ConversationOpeners {
	private final Map<ConversationType, ConversationOpener> openers = new EnumMap<>(ConversationType.class);

	public ConversationOpeners(@NotNull List<ConversationOpener> openers) {
		openers.forEach(opener -> this.openers.put(opener.type(), opener));
	}

	/**
	 * @param type a type of conversation
	 * @return its opener
	 */
	public @NotNull ConversationOpener of(@NotNull ConversationType type) {
		ConversationOpener opener = openers.get(type);
		if (opener == null) throw new IllegalStateException("No opener of " + type + " conversations");

		return opener;
	}
}
