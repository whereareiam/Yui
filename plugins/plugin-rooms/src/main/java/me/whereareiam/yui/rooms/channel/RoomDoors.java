package me.whereareiam.yui.rooms.channel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.rooms.model.RoomSettings;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Where rooms open, as {@code rooms.yml} names it through Atlas: the doors, which may sit in any category, and the
 * category every room opens in, however it was opened. Without one in the file, a room opens in the category of the door
 * it was opened through, and one from {@code /room} or {@code rooms:open} in the first door's; without a door either, in
 * Conversations' own of {@code defaults.voice}.
 */
@Component
@RequiredArgsConstructor
public class RoomDoors {
	private final @NotNull ObjectProvider<RoomSettings> settings;
	private final @NotNull Atlas atlas;
	private final @NotNull HomeGuild home;

	/**
	 * @param channel a voice channel, by id
	 * @return whether it is a door
	 */
	public boolean door(long channel) {
		return doors().anyMatch(door -> door == channel);
	}

	/**
	 * @return the first door, to point members to
	 */
	public @NotNull Optional<VoiceChannel> first() {
		Guild guild = home.guild();
		if (guild == null) return Optional.empty();

		return doors().map(guild::getVoiceChannelById).filter(Objects::nonNull).findFirst();
	}

	/**
	 * @return the category a room from {@code /room} or {@code rooms:open} opens in: the file's, or the first door's;
	 * empty for those of {@code defaults.voice} in {@code conversations.yml}
	 */
	public @NotNull Optional<CategoryRef> category() {
		return opensIn(first());
	}

	/**
	 * @param door the door a room is opened through
	 * @return the category the room opens in: the file's, or the door's; empty for those of {@code defaults.voice} in
	 * {@code conversations.yml}
	 */
	public @NotNull Optional<CategoryRef> category(@NotNull AudioChannel door) {
		return opensIn(Optional.of(door));
	}

	private Optional<CategoryRef> opensIn(Optional<? extends AudioChannel> door) {
		CategoryRef category = settings.getObject().getCategory();
		if (category != null) return Optional.of(category);

		return door.map(AudioChannel::getParentCategory).map(Category::getId).map(CategoryRef::of);
	}

	private Stream<Long> doors() {
		return settings.getObject().getDoors().stream().flatMap(door -> atlas.ids(door).stream());
	}
}
