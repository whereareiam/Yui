package me.whereareiam.yui.rooms.channel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.rooms.model.RoomSettings;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Where rooms open, as {@code rooms.yml} names it through Atlas: the doors, and the category {@code /room} opens rooms
 * in, which is the first door's when the file names none; without a door, Conversations' own of {@code defaults.voice}.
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
	 * @return the category {@code /room} opens rooms in; empty for those of {@code defaults.voice} in
	 * {@code conversations.yml}
	 */
	public @NotNull Optional<CategoryRef> category() {
		CategoryRef category = settings.getObject().getCategory();
		if (category != null) return Optional.of(category);

		return first().map(VoiceChannel::getParentCategory).map(Category::getId).map(CategoryRef::of);
	}

	private Stream<Long> doors() {
		return settings.getObject().getDoors().stream().flatMap(door -> atlas.ids(door).stream());
	}
}
