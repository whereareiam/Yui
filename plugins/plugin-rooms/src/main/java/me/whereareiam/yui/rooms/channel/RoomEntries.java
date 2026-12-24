package me.whereareiam.yui.rooms.channel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.AccessRequirements;
import me.whereareiam.yui.api.authority.ChannelAccess;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Whom a room lets in besides its owner and invited members, as the access entries of its voice conversation. Nobody
 * gets further than the category it is in lets them: everyone, for a room, is everyone who sees that category. They join
 * an open room, or see one they may not join; the room's rule is one entry per role or one for its languages; those who
 * moderate the category moderate the room; and kicked members are denied joining. The owner and invited members are the
 * conversation's people, whom Conversations lets in itself. A locked room drops its rule, so only they may join. A room
 * whose channel is not made yet has no category, so it lets in nobody else.
 */
@Component
@RequiredArgsConstructor
public class RoomEntries {
	private final @NotNull ChannelAccess access;
	private final @NotNull HomeGuild home;

	/**
	 * @param room a room
	 * @return the entries of its conversation
	 */
	public @NotNull List<AccessEntry> of(@NotNull KeptRoom room) {
		List<AccessEntry> category = category(room);
		List<Requirements> seeing = category.stream()
				.filter(entry -> !moderates(entry) && entry.allowed().contains(Permission.VIEW_CHANNEL))
				.map(AccessEntry::getRequires)
				.toList();

		Setup setup = room.getSetup();
		List<AccessEntry> entries = new ArrayList<>(category.stream().filter(RoomEntries::moderates).toList());
		everyone(room).ifPresent(level -> seeing.forEach(each -> entries.add(new AccessEntry(level, each, null, null))));
		if (!room.isLocked()) rule(setup).flatMap(rule -> joining(rule, seeing, setup.isVisible())).forEach(entries::add);
		category.stream()
				.filter(entry -> entry.getDeny().contains(Permission.VIEW_CHANNEL))
				.map(entry -> new AccessEntry(null, entry.getRequires(), null, Set.of(Permission.VIEW_CHANNEL)))
				.forEach(entries::add);
		if (!room.getBarred().isEmpty()) entries.add(barred(room.getBarred(), setup.isVisible()));

		return List.copyOf(entries);
	}

	private List<AccessEntry> category(KeptRoom room) {
		VoiceChannel channel = home.channel(VoiceChannel.class, room.getChannel());

		return channel == null ? List.of() : access.entries(channel.getParentCategoryIdLong());
	}

	private static boolean moderates(AccessEntry entry) {
		return entry.getLevel() == AccessLevel.MODERATE;
	}

	// What everyone who sees the category may do: join an open room, see one that is not hidden, or nothing.
	private static Optional<AccessLevel> everyone(KeptRoom room) {
		if (!room.isLocked() && room.getSetup().getAdmission() == Admission.EVERYONE) return Optional.of(AccessLevel.VOICE);

		return room.getSetup().isVisible() ? Optional.of(AccessLevel.READ) : Optional.empty();
	}

	private static Stream<Requirements> rule(Setup setup) {
		return switch (setup.getAdmission()) {
			case ROLES -> setup.getRoles().stream().map(role -> AccessRequirements.of("role", List.of(role)));
			case LANGUAGES -> Stream.of(AccessRequirements.of("language",
					setup.getLanguages().stream().map(DiscordLocale::getLocale).sorted().toList()));
			case EVERYONE, INVITED -> Stream.empty();
		};
	}

	// Who sees a room because they see its category needs only the rest to join it, and nobody joins a channel they do not
	// see; so a role of the rule keeps an overwrite of its own. A hidden room shows itself to those the rule lets in.
	private static Stream<AccessEntry> joining(Requirements rule, List<Requirements> seeing, boolean visible) {
		if (!visible) return seeing.stream()
				.map(each -> new AccessEntry(AccessLevel.VOICE, AccessRequirements.both(each, rule), null, null));

		EnumSet<Permission> joining = EnumSet.copyOf(AccessLevel.VOICE.getPermissions());
		joining.remove(Permission.VIEW_CHANNEL);

		return Stream.of(new AccessEntry(null, rule, joining, null));
	}

	private static AccessEntry barred(Collection<Long> members, boolean visible) {
		EnumSet<Permission> deny = EnumSet.of(Permission.VOICE_CONNECT);
		if (!visible) deny.add(Permission.VIEW_CHANNEL);

		return new AccessEntry(null, AccessRequirements.of("user", members.stream().sorted().toList()), null, deny);
	}
}
