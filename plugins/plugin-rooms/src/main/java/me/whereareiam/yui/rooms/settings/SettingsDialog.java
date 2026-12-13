package me.whereareiam.yui.rooms.settings;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.Dialog;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.channel.RoomTexts;
import me.whereareiam.yui.rooms.message.GeneratedRoomMessages;
import me.whereareiam.yui.rooms.message.GeneratedSettingsMessages;
import me.whereareiam.yui.rooms.message.SettingsMessages;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.panel.RoomView;
import me.whereareiam.yui.rooms.room.RoomRegistry;
import me.whereareiam.yui.rooms.room.RoomService;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * A room's Settings: its name and limit, who may join, which roles or languages, whether others see it, and what
 * happens when its owner leaves; then a preview of the setup and the button that applies it.
 */
@RequiredArgsConstructor
final class SettingsDialog implements Dialog<SettingsDraft> {
	private static final SettingsMessages MESSAGES = new GeneratedSettingsMessages();

	private final @NotNull SettingsDraft draft;
	private final @NotNull List<DialogPage<SettingsDraft>> pages;
	private final @NotNull RoomRegistry registry;
	private final @NotNull RoomService rooms;
	private final @NotNull RoomTexts words;
	private final @NotNull RoomView view;
	private final @NotNull TextService texts;

	@Override
	public @NotNull SettingsDraft start() {
		return draft;
	}

	@Override
	public @NotNull List<DialogPage<SettingsDraft>> pages() {
		return pages;
	}

	@Override
	public @NotNull MessageEmbed preview(@NotNull SettingsDraft state, @NotNull Fluctlight user) {
		Setup setup = state.toSetup();
		return view.settings(setup, words.name(setup, state.getChoices().getOwnerName()), user).build();
	}

	@Override
	public @NotNull String confirmLabel(@NotNull SettingsDraft state, @NotNull Fluctlight user) {
		return texts.resolve(MESSAGES.apply(), user);
	}

	@Override
	public @NotNull CompletableFuture<String> confirm(@NotNull SettingsDraft state, @NotNull Fluctlight user) {
		return registry.at(state.getChannel())
				.filter(room -> room.owner() == user.getId())
				.map(room -> {
					rooms.apply(room, state.toSetup());
					return CompletableFuture.completedFuture(texts.resolve(MESSAGES.applied(), user));
				})
				.orElseGet(() -> CompletableFuture.failedFuture(new IllegalStateException(
						texts.resolve(new GeneratedRoomMessages().problems().noRoom(), user))));
	}
}
