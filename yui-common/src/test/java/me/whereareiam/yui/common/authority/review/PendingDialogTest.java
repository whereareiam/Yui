package me.whereareiam.yui.common.authority.review;

import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.common.authority.layout.ChannelLayout;
import me.whereareiam.yui.common.authority.layout.DeclaredKey;
import me.whereareiam.yui.common.authority.pending.Pending;
import me.whereareiam.yui.common.authority.pending.PendingLines;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * The review: a page per waiting change, each left for later until the operator decides, and a preview of what they
 * decided.
 */
class PendingDialogTest {
	private static final Pending.Deletion OLD_HELP =
			new Pending.Deletion(new ChannelLayout.Leftover(DeclaredKey.channel("old-help"), 1L, "old-help"));
	private static final Pending.Take SOCIALISMUS = new Pending.Take(2L, "s-help-ru", Set.of(7L, 8L), Set.of());

	private final Fluctlight user = Fluctlight.builder().user(mock(User.class)).primaryLanguage(DiscordLocale.ENGLISH_US).build();

	@Test
	void everyChange_StartsLeftForLater_OnAPageOfItsOwn() {
		PendingDialog dialog = dialog();

		assertEquals(Map.of(OLD_HELP, Decision.LATER, SOCIALISMUS, Decision.LATER), dialog.start());
		assertEquals(2, dialog.pages().size());
	}

	@Test
	void aChoice_IsKeptAndMarkedAsChosen() {
		PendingDialog dialog = dialog();
		Map<Pending, Decision> state = dialog.start();
		DialogPage<Map<Pending, Decision>> page = dialog.pages().getFirst();

		page.chosen(state, List.of("decline"));

		assertEquals(Decision.DECLINE, state.get(OLD_HELP));
		List<SelectOption> options = page.choices(state, user);
		assertEquals(List.of("confirm", "decline", "later"), options.stream().map(SelectOption::getValue).toList());
		assertTrue(options.get(1).isDefault());
	}

	@Test
	void thePreview_ListsOnlyWhatWasDecided() {
		PendingDialog dialog = dialog();
		Map<Pending, Decision> state = dialog.start();
		state.put(SOCIALISMUS, Decision.CONFIRM);

		String preview = dialog.preview(state, user).getDescription();

		assertTrue(preview.contains("channels.pending.preview.confirmed"), preview);
		assertFalse(preview.contains("channels.pending.preview.declined"), preview);
	}

	private PendingDialog dialog() {
		KeyTextService texts = new KeyTextService();
		PendingDialog.Decide decide = (decisions, confirmer) -> CompletableFuture.completedFuture(decisions.size());

		return new PendingDialog(List.of(OLD_HELP, SOCIALISMUS), decide, new PendingLines(texts), texts, new PlainEmbeds());
	}
}
