package me.whereareiam.yui.rooms.channel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Whom a room lets in besides its owner and invited members, as the access entries of its voice conversation: an entry
 * for everyone when the room is open, or seen by those who may not join; the room's rule, one entry per role or one for
 * its languages; and kicked members, denied joining. The owner and invited members are the conversation's people, whom
 * Conversations lets in itself. A locked room drops its rule, so only they may join.
 */
@Component
@RequiredArgsConstructor
public class RoomEntries {
	private final @NotNull ConfigReader reader;

	/**
	 * @param room a room
	 * @return the entries of its conversation
	 */
	public @NotNull List<AccessEntry> of(@NotNull KeptRoom room) {
		Setup setup = room.getSetup();
		List<AccessEntry> entries = new ArrayList<>();
		everyone(room).ifPresent(level -> entries.add(new AccessEntry(level, Requirements.none(), null, null)));
		if (!room.isLocked()) entries.addAll(rule(setup));
		if (!room.getBarred().isEmpty()) entries.add(barred(room.getBarred(), setup.isVisible()));

		return entries;
	}

	// What everyone may do: join an open room, see one that is not hidden, or nothing.
	private static Optional<AccessLevel> everyone(KeptRoom room) {
		if (!room.isLocked() && room.getSetup().getAdmission() == Admission.EVERYONE) return Optional.of(AccessLevel.VOICE);

		return room.getSetup().isVisible() ? Optional.of(AccessLevel.READ) : Optional.empty();
	}

	private List<AccessEntry> rule(Setup setup) {
		return switch (setup.getAdmission()) {
			case ROLES -> setup.getRoles().stream().map(role -> join(requires("role", List.of(role)))).toList();
			case LANGUAGES -> {
				List<String> languages = setup.getLanguages().stream().map(DiscordLocale::getLocale).toList();
				yield List.of(join(requires("language", languages)));
			}
			case EVERYONE, INVITED -> List.of();
		};
	}

	private AccessEntry barred(Collection<Long> members, boolean visible) {
		EnumSet<Permission> deny = EnumSet.of(Permission.VOICE_CONNECT);
		if (!visible) deny.add(Permission.VIEW_CHANNEL);

		return new AccessEntry(null, requires("user", members), null, deny);
	}

	private Requirements requires(String condition, Collection<?> values) {
		String list = values.stream().map(value -> "\"" + value + "\"").sorted().collect(Collectors.joining(", "));

		return reader.parse("- " + condition + ": [" + list + "]", Requirements.class);
	}

	private static AccessEntry join(Requirements requires) {
		return new AccessEntry(AccessLevel.VOICE, requires, null, null);
	}
}
