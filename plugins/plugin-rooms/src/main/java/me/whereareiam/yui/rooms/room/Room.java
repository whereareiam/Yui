package me.whereareiam.yui.rooms.room;

import lombok.Value;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.VoiceConversation;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.model.Succession;
import me.whereareiam.yui.rooms.type.Departure;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.SequencedSet;
import java.util.Set;
import java.util.function.LongPredicate;

/**
 * One open room as it stands: its voice conversation, whose people are its owner and the members invited to it and
 * which knows who is in it, and what Rooms keeps of it besides. A change makes a new one.
 */
@Value
public class Room {
	/**
	 * The part of a room's owner: the conversation is for them, so it is found by them, a member owns one room at a
	 * time, and it closes once nobody owns it.
	 */
	public static final @NotNull ConversationPart OWNER = ConversationPart.builder("owner").counted(true).build();

	/**
	 * The part of a member invited to a room: let in whatever the room's rule, without the room being theirs.
	 */
	public static final @NotNull ConversationPart GUEST = ConversationPart.builder("guest").build();

	@NotNull VoiceConversation conversation;

	@NotNull KeptRoom kept;

	/**
	 * @return the room's voice channel, by id
	 */
	public long channel() {
		return kept.getChannel();
	}

	/**
	 * @return its owner, by user id; 0 while it is handed over
	 */
	public long owner() {
		return conversation.people(OWNER).stream().findFirst().orElse(0L);
	}

	/**
	 * @return the members invited to it, by user id
	 */
	public @NotNull Set<Long> invited() {
		return conversation.people(GUEST);
	}

	/**
	 * @return who is in it, in the order they came
	 */
	public @NotNull SequencedSet<Long> present() {
		return conversation.getPresent();
	}

	public @NotNull Setup setup() {
		return kept.getSetup();
	}

	/**
	 * @return whether its owner is away while others are in it
	 */
	public boolean ownerAway() {
		Set<Long> present = present();
		return !present.isEmpty() && !present.contains(owner());
	}

	/**
	 * What happens now that the owner left and others stay, by a departure rule. A room nobody may take over stays the
	 * owner's.
	 *
	 * @param departure the rule: the room's own, or the server's default for an owner who did not answer
	 * @param free      whether a member may take the room over: one who owns another room may not
	 * @return what happens
	 */
	public @NotNull Succession succession(@NotNull Departure departure, @NotNull LongPredicate free) {
		return switch (departure) {
			case KEEP -> Succession.keep();
			case PASS_ON -> passingOn(free);
			case PASS_TO -> passingTo(setup().getHeir(), free);
			case CLOSE -> Succession.close();
			case ASK -> Succession.ask();
		};
	}

	/**
	 * Passing the room to a member: to them while they are in it and may take it over, or else on to whoever is in it
	 * longest.
	 *
	 * @param heir the member, by user id
	 * @param free whether a member may take the room over
	 * @return what happens
	 */
	public @NotNull Succession passingTo(long heir, @NotNull LongPredicate free) {
		if (heir != owner() && present().contains(heir) && free.test(heir)) return Succession.passTo(heir);

		return passingOn(free);
	}

	/**
	 * @param free whether a member may take the room over
	 * @return the members in it but its owner who may take it over, in the order they came
	 */
	public @NotNull List<Long> heirs(@NotNull LongPredicate free) {
		long owner = owner();

		return present().stream().filter(member -> member != owner && free.test(member)).toList();
	}

	private Succession passingOn(LongPredicate free) {
		return heirs(free).stream().findFirst().map(Succession::passTo).orElseGet(Succession::keep);
	}
}
