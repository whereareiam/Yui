package me.whereareiam.yui.tickets.open;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Anyone else?: No goes on at once; Yes shows the member menu and waits until someone is picked.
 */
class PeoplePageTest {
	private final PeoplePage page = new PeoplePage(new KeyTextService(), new PlainEmbeds());
	private final Fluctlight mara = Fluctlight.builder().user(mock(User.class)).primaryLanguage(DiscordLocale.ENGLISH_US).build();

	@Test
	void noGoesOn() {
		TicketDraft draft = new TicketDraft(1L);
		assertFalse(page.complete(draft));

		page.chosen(draft, List.of("no"));

		assertTrue(page.complete(draft));
		assertEquals(0, page.people(draft, mara));
	}

	@Test
	void yesWaitsForThePeople() {
		TicketDraft draft = new TicketDraft(1L);
		page.chosen(draft, List.of("yes"));

		assertEquals(5, page.people(draft, mara));
		assertFalse(page.complete(draft));

		page.picked(draft, List.of(7L, 7L, 8L));

		assertEquals(List.of(7L, 8L), draft.getPeople());
		assertTrue(page.complete(draft));
	}
}
