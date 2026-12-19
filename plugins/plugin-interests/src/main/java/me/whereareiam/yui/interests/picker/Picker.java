package me.whereareiam.yui.interests.picker;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogHandle;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.dialog.HostedDialog;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.interests.model.Groups;
import me.whereareiam.yui.interests.service.GroupNames;
import me.whereareiam.yui.interests.service.ItemPicks;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Lets a member pick items, a page for each group, as a dialog Yui hosts on a message: in onboarding on the onboarding
 * message, every group shown to the member in turn, and in {@code /interests} one group over the reply. Each pick is
 * saved at once, and the pages that follow from it are shown or left out.
 */
@Component
@RequiredArgsConstructor
public class Picker {
	private final DialogService dialogs;
	private final ObjectProvider<Groups> groups;
	private final ItemPicks picks;
	private final GroupNames names;
	private final TextService texts;
	private final Embeds embeds;

	/**
	 * Opens the picker on the first of the groups shown to the member.
	 *
	 * @param place  puts the first page where it belongs
	 * @param member the member
	 * @param asked  the groups it may ask, in order; a page applies while its group is shown
	 * @param shown  the groups shown to the member now, at least one of them asked
	 * @param done   what follows the last page, with what the message shows afterwards, or empty to leave it
	 * @return the picker, to end it before the member is done
	 */
	public @NotNull DialogHandle open(
			@NotNull Function<MessageEditData, CompletableFuture<?>> place,
			@NotNull Fluctlight member,
			@NotNull List<String> asked,
			@NotNull List<String> shown,
			@NotNull Function<Picks, CompletableFuture<Optional<MessageEditData>>> done
	) {
		Groups now = groups.getObject();
		List<DialogPage<Picks>> pages = asked.stream()
				.flatMap(id -> now.group(id).stream().<DialogPage<Picks>>map(group -> new GroupPage(id, group, names, texts, embeds)))
				.toList();
		Picks start = new Picks(member.getId(), picks.picked(member.getId()), shown);

		return dialogs.host(place, member, new PickerDialog(start, pages, done));
	}

	@RequiredArgsConstructor
	private final class PickerDialog implements HostedDialog<Picks> {
		private final @NotNull Picks start;
		private final @NotNull List<DialogPage<Picks>> pages;
		private final @NotNull Function<Picks, CompletableFuture<Optional<MessageEditData>>> done;

		@Override
		public @NotNull Picks start() {
			return start;
		}

		@Override
		public @NotNull List<DialogPage<Picks>> pages() {
			return pages;
		}

		@Override
		public @NotNull CompletableFuture<Void> save(@NotNull Picks state, @NotNull Fluctlight member) {
			String group = state.getGroup();
			CompletableFuture<Void> saved = group == null
					? CompletableFuture.completedFuture(null)
					: picks.pick(state.getMember(), group, state.getChosen());

			return saved.thenCompose(ignored -> picks.shownGroups(state.getMember()))
					.thenAccept(shown -> state.saved(picks.picked(state.getMember()), shown));
		}

		@Override
		public @NotNull CompletableFuture<Optional<MessageEditData>> done(@NotNull Picks state, @NotNull Fluctlight member) {
			return done.apply(state);
		}
	}
}
