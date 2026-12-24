package me.whereareiam.yui.identica.link;

import me.whereareiam.yui.identica.FakeInstance;
import me.whereareiam.yui.identica.IdenticaTestbed;
import me.whereareiam.yui.identica.Press;
import me.whereareiam.yui.links.api.model.LinkInvitation;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static me.whereareiam.yui.identica.IdenticaTestbed.MEMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

/**
 * Tests what Links finds in Identica.
 */
class NetworkAccountsTest {
	private static final String SHOWN = "{\"status\":\"OK\",\"links\":[],\"accounts\":[{\"id\":\"a\",\"name\":\"Mira\"}]}";
	private static final String NONE = "{\"status\":\"OK\",\"links\":[],\"accounts\":[]}";

	private final IdenticaTestbed yui = new IdenticaTestbed();

	@AfterEach
	void close() {
		yui.close();
	}

	@Test
	void eachNetwork_CanBeLinked_WithTheStepsAndTheButton() {
		assertEquals(List.of("lantern"), accounts().names());

		LinkInvitation invitation = accounts().invitation("lantern", MEMBER);
		assertEquals("Link account", invitation.getButton());
		assertTrue(invitation.getDescription().contains("`/link`"));
	}

	@Test
	void linking_BeginsWithTheFormForTheCode() {
		ButtonInteractionEvent click = Press.none().interaction(ButtonInteractionEvent.class, MEMBER);

		accounts().begin("lantern", click);

		ArgumentCaptor<Modal> form = ArgumentCaptor.forClass(Modal.class);
		verify(click).replyModal(form.capture());
		assertEquals("identica-link:lantern", form.getValue().getId());
	}

	@Test
	void whetherAMemberIsLinked_IsAskedOfTheNetwork() {
		assertFalse(accounts().isLinked("lantern", MEMBER).join());

		assertTrue(asked(SHOWN).join());
		assertFalse(asked(NONE).join());
	}

	private CompletableFuture<Boolean> asked(String answer) {
		FakeInstance proxy = yui.instance("proxy-1").answering(message -> answer).start();
		if (!proxy.isHeld()) proxy.start();

		return accounts().isLinked("lantern", MEMBER);
	}

	private NetworkAccounts accounts() {
		return yui.bean(NetworkAccounts.class);
	}
}
