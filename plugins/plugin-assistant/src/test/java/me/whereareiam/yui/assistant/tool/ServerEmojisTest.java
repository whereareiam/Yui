package me.whereareiam.yui.assistant.tool;

import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.yui.assistant.agent.model.config.EmojisEntry;
import net.dv8tion.jda.api.entities.emoji.CustomEmoji;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServerEmojisTest {
	private static final Exchange EXCHANGE = new Exchange("1", ChatScope.channel("1"), new Speaker("1", "Ann"), "hi");
	private static final List<CustomEmoji> SERVER = List.of(Emoji.fromCustom("yui_wave", 11L, false),
			Emoji.fromCustom("baka_spin", 12L, true), Emoji.fromCustom("old_logo", 13L, false));

	private final ServerEmojis emojis = new ServerEmojis(SERVER, new EmojisEntry());

	@Test
	void aKnownName_BecomesTheEmoji_AnimatedOnesIncluded() {
		assertEquals("Hi <:yui_wave:11> and <a:baka_spin:12>!", emojis.written("Hi :yui_wave: and :baka_spin:!"));
	}

	@Test
	void anUnknownName_StaysAsWritten() {
		assertEquals("Time 12:30:00 and :not_here:", emojis.written("Time 12:30:00 and :not_here:"));
	}

	@Test
	void code_AndEmojisAlreadyWritten_StayAsTheyAre() {
		String text = "Use `:yui_wave:` or\n```\n:baka_spin:\n```\n<:yui_wave:11> :yui_wave:";

		assertEquals("Use `:yui_wave:` or\n```\n:baka_spin:\n```\n<:yui_wave:11> <:yui_wave:11>", emojis.written(text));
	}

	@Test
	void theAgent_IsToldTheEmojisItMayWrite_WithWhatTheyShow() {
		EmojisEntry entry = new EmojisEntry();
		entry.setExclude(List.of("old_logo"));
		entry.setDescribe(Map.of("yui_wave", "Yui waving"));
		ServerEmojis filtered = new ServerEmojis(SERVER, entry);

		String told = filtered.contribute(EXCHANGE).getInstructions().getFirst();

		assertEquals("The server's own emojis, which you may use now and then by writing :name: (write no other emoji codes): "
				+ "yui_wave (Yui waving), baka_spin.", told);
		assertEquals(":old_logo:", filtered.written(":old_logo:"));
	}

	@Test
	void include_KeepsOnlyTheNamedEmojis() {
		EmojisEntry entry = new EmojisEntry();
		entry.setInclude(List.of("baka_spin"));

		assertEquals(":yui_wave: <a:baka_spin:12>", new ServerEmojis(SERVER, entry).written(":yui_wave: :baka_spin:"));
	}
}
