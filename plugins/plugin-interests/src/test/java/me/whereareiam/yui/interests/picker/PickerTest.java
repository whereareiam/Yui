package me.whereareiam.yui.interests.picker;

import me.whereareiam.yui.api.dialog.DialogHandle;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.dialog.HostedDialog;
import me.whereareiam.yui.api.dialog.RecordingDialogService;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.interests.InterestsTestbed;
import me.whereareiam.yui.interests.service.GroupNames;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.utils.messages.MessageEditBuilder;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The picker is a hosted dialog with a page for each group it asks: a page applies while its group is shown, a pick is
 * saved as it is made and shows the groups that follow from it, and a page is complete once the group's least is
 * picked.
 */
class PickerTest {
	private static final long MEMBER = InterestsTestbed.MEMBER;

	private final InterestsTestbed testbed = new InterestsTestbed();
	private final RecordingDialogService dialogs = new RecordingDialogService();
	private final MessageEditData overview = new MessageEditBuilder().setContent("Overview").build();
	private HostedDialog<Picks> dialog;
	private Fluctlight member;

	@BeforeEach
	void setUp() {
		member = testbed.member();
		Picker picker = new Picker(dialogs, testbed.getGroups(), testbed.getPicks(), new GroupNames(new KeyTextService()),
				new KeyTextService(), new PlainEmbeds());
		List<String> shown = testbed.getPicks().shownGroups(MEMBER).join();
		DialogHandle returned = picker.open(message -> CompletableFuture.completedFuture(null), member,
				List.of("reasons", "software", "german"), shown, state -> CompletableFuture.completedFuture(Optional.of(overview)));

		RecordingDialogService.Hosted hosted = dialogs.hosted().getFirst();
		assertSame(hosted, returned);
		assertSame(member, hosted.user());
		dialog = hosted.dialog(Picks.class);
	}

	@Test
	void aPage_AppliesWhileItsGroupIsShown() {
		Picks picks = dialog.start();

		assertEquals(List.of(true, false, true), dialog.pages().stream().map(page -> page.applies(picks)).toList());
	}

	@Test
	void aPick_IsSavedAndShowsTheGroupsThatFollowFromIt() {
		Picks picks = dialog.start();
		DialogPage<Picks> reasons = dialog.pages().getFirst();

		reasons.chosen(picks, List.of("development"));
		dialog.save(picks, member).join();

		assertEquals(Set.of("development"), testbed.getPicks().active(MEMBER));
		assertEquals(Set.of("development"), picks.getPicked());
		assertTrue(dialog.pages().get(1).applies(picks));
		List<String> chosen = reasons.choices(picks, member).stream().filter(SelectOption::isDefault).map(SelectOption::getValue).toList();
		assertEquals(List.of("development"), chosen);
	}

	@Test
	void aPage_IsCompleteOnceItsGroupsLeastIsPicked() {
		Picks picks = dialog.start();
		DialogPage<Picks> software = dialog.pages().get(1);
		assertFalse(software.complete(picks));
		assertEquals(1, software.most(picks));

		dialog.pages().getFirst().chosen(picks, List.of("development"));
		dialog.save(picks, member).join();
		software.chosen(picks, List.of("yui"));
		dialog.save(picks, member).join();

		assertTrue(software.complete(picks));
		assertEquals(Set.of("development", "yui"), testbed.getPicks().active(MEMBER));
	}

	@Test
	void done_IsTheCallers() {
		assertEquals(Optional.of(overview), dialog.done(dialog.start(), member).join());
	}
}
