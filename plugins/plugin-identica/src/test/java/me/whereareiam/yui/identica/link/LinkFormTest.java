package me.whereareiam.yui.identica.link;

import me.whereareiam.yui.identica.FakeInstance;
import me.whereareiam.yui.identica.IdenticaTestbed;
import me.whereareiam.yui.identica.Press;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static me.whereareiam.yui.identica.IdenticaTestbed.MEMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests linking, from the code a member enters to how it ended in the game.
 */
class LinkFormTest {
	private static final String LINK = "\"user\":\"" + MEMBER + "\",\"account\":{\"id\":\"a\",\"name\":\"Mira\"}";
	private static final String ASK = "{\"status\":\"ASK_IN_GAME\",\"account\":{\"id\":\"a\",\"name\":\"Mira\"}}";
	private static final String NO_LINKS = "{\"status\":\"OK\",\"links\":[]}";

	private final IdenticaTestbed yui = new IdenticaTestbed();

	@AfterEach
	void close() {
		yui.close();
	}

	@Test
	void aCode_IsConfirmedInTheGame_AndTheReplyTellsHowItEnded() {
		FakeInstance proxy = redeeming(ASK);
		Press linked = enter();
		assertTrue(linked.embed().getDescription().startsWith("**Confirm it in the game**"));
		assertEquals("K7QM-4XPA", proxy.last().path("code").asText());
		assertEquals("moss", proxy.last().path("userName").asText());

		proxy.tell("{\"type\":\"link.created\"," + LINK + "}");
		assertEquals("**Mira** is linked to your Discord account now.", linked.embed().getDescription());

		Press declined = enter();
		proxy.tell("{\"type\":\"link.declined\"," + LINK + "}");
		assertEquals("**Mira** was not linked: it was declined in the game.", declined.embed().getDescription());
	}

	@Test
	void aCodeThatIsNotTaken_SaysWhy() {
		redeeming("{\"status\":\"UNKNOWN_CODE\"}");
		enter();

		assertEquals(List.of("warning identica.link.problem.unknown-code"), yui.getReplies().recorded());
	}

	private Press enter() {
		Press press = Press.none();
		ModalInteractionEvent event = press.interaction(ModalInteractionEvent.class, MEMBER);
		ModalMapping code = mock(ModalMapping.class);
		when(code.getAsString()).thenReturn(" K7QM-4XPA ");
		doReturn("identica-link:lantern").when(event).getModalId();
		doReturn(code).when(event).getValue("code");
		yui.bean(LinkForm.class).onModalInteraction(event);

		return press;
	}

	private FakeInstance redeeming(String outcome) {
		FakeInstance proxy = yui.instance("proxy-1")
				.answering(message -> message.path("type").asText().equals("links.list") ? NO_LINKS : outcome)
				.start();
		settle(proxy);

		return proxy;
	}

	// The instance connects before it holds a request, so the links are asked for within its first one.
	private void settle(FakeInstance proxy) {
		if (!proxy.isHeld()) proxy.start();
	}
}
