package me.whereareiam.yui.common.conversation.config;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.ConversationType;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The values a {@code conversations.yml} setting takes when the file does not name it. Every type is allowed; a
 * thread needs a {@code defaults.thread.parent}, and a channel and a voice conversation {@code categories} in their
 * group, or the call's own, before it can open. A voice conversation closes after standing empty for a minute, and is
 * never among {@code via} by default: only a call that names it opens one.
 */
@Component
public class ConversationsTemplate implements DefaultsProvider<Conversations> {
	@Override
	public Conversations supply(Conversations conversations) {
		conversations.setTypes(types());
		conversations.setDefaults(defaults());

		return conversations;
	}

	private static Conversations.Types types() {
		Conversations.ThreadKind thread = new Conversations.ThreadKind();
		thread.setEnabled(true);
		thread.setArchive(Duration.parse("1h"));

		Conversations.Types types = new Conversations.Types();
		types.setDirect(enabled());
		types.setThread(thread);
		types.setChannel(enabled());
		types.setVoice(enabled());

		return types;
	}

	private static Conversations.Kind enabled() {
		Conversations.Kind kind = new Conversations.Kind();
		kind.setEnabled(true);

		return kind;
	}

	private static Conversations.Defaults defaults() {
		Conversations.Close close = new Conversations.Close();
		close.setIdle(Duration.parse("15m"));
		close.setAfter(Duration.parse("2h"));
		close.setWarn(Duration.parse("30s"));
		close.setRemind(List.of());

		Conversations.Limit limit = new Conversations.Limit();
		limit.setOpen(1);
		limit.setCooldown(Duration.parse("10m"));

		Conversations.Transcript transcript = new Conversations.Transcript();
		transcript.setAudit(true);

		Conversations.Defaults defaults = new Conversations.Defaults();

		defaults.setVia(List.of(ConversationType.DIRECT, ConversationType.THREAD, ConversationType.CHANNEL));
		defaults.setMention(true);
		defaults.setStaff(List.of());
		defaults.setClose(close);
		defaults.setLimit(limit);
		defaults.setTranscript(transcript);

		defaults.setThread(new Conversations.Thread());
		defaults.setChannel(new Conversations.Channel());
		defaults.setVoice(voice());

		return defaults;
	}

	private static Conversations.Voice voice() {
		Conversations.Voice voice = new Conversations.Voice();
		voice.setEmpty(Duration.parse("1m"));

		return voice;
	}
}
