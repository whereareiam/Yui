package me.whereareiam.yui.rooms.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/rooms.yml}: a room's name, who may join and what happens when its owner leaves in words,
 * opening a room, what Yui writes in a room's chat, and what it asks an owner who left. A name and what the chat reads
 * are in the server's language, since everyone in a room reads them; replies only one member sees are in theirs.
 */
@Messages("rooms.rooms")
public interface RoomMessages {
	/**
	 * @param name the room's own name, the owner's name until they give it one
	 * @return the voice channel's name
	 */
	@Default("Room · {name}")
	@NotNull Message name(@NotNull String name);

	@NotNull Admissions admissions();

	@NotNull Departures departures();

	@NotNull Opening opening();

	@NotNull Notices notices();

	@NotNull Leaving leaving();

	@NotNull Problems problems();

	/**
	 * Who may join, as the panel and Settings name it.
	 */
	interface Admissions {
		@Default("Everyone")
		@NotNull Message everyone();

		@Default("Members with a role…")
		@NotNull Message roles();

		@Default("Members with {roles}")
		@NotNull Message rolesOf(@NotNull String roles);

		@Default("Members who speak…")
		@NotNull Message languages();

		@Default("Speakers of {languages}")
		@NotNull Message languagesOf(@NotNull String languages);

		@Default("Only invited members")
		@NotNull Message invited();
	}

	/**
	 * What happens when the owner leaves, as the panel and Settings name it.
	 */
	interface Departures {
		@Default("It stays theirs")
		@NotNull Message keep();

		@Default("It passes to whoever is in it longest")
		@NotNull Message passOn();

		@Default("It passes to {member}")
		@NotNull Message passTo(@NotNull String member);

		@Default("It closes for everyone")
		@NotNull Message close();

		@Default("Yui asks them")
		@NotNull Message ask();
	}

	/**
	 * {@code /room} for a member without a room, and a room it opened.
	 */
	interface Opening {
		@Default("You have no room yet")
		@NotNull Message title();

		@Default("Join a door such as {door}, or create one here.")
		@NotNull Message description(@NotNull String door);

		@Default("Create one here.")
		@NotNull Message noDoor();

		@Default("Create from a preset…")
		@NotNull Message fromPreset();

		@Default("Your room {room} is ready. Join it within {time}, or it closes.")
		@NotNull Message created(@NotNull String room, @NotNull String time);

		@Default("Your room {room} is ready.")
		@NotNull Message ready(@NotNull String room);
	}

	/**
	 * What Yui writes in a room's chat.
	 */
	interface Notices {
		@Default("{members}, {owner} invited you here. Join the voice channel above.")
		@NotNull Message invited(@NotNull String members, @NotNull String owner);

		@Default("Moved out and kept out: {members}. Inviting them lets them back.")
		@NotNull Message kicked(@NotNull String members);

		@Default("{member} now owns this room.")
		@NotNull Message handedOver(@NotNull String member);
	}

	/**
	 * What Yui asks in the room's chat when its owner left, others stay and their setup says to ask.
	 */
	interface Leaving {
		@Default("{owner}, you left your room")
		@NotNull Message title(@NotNull String owner);

		@Default("Others are still in it. If you do not answer within {time}: {fallback}.")
		@NotNull Message description(@NotNull String time, @NotNull String fallback);

		@Default("Keep it mine")
		@NotNull Message keep();

		@Default("Pass it on")
		@NotNull Message passOn();

		@Default("Close it")
		@NotNull Message close();

		@Default("Pass it to…")
		@NotNull Message passTo();
	}

	interface Problems {
		@Default("Only {owner} can change this room.")
		@NotNull Message notOwner(@NotNull String owner);

		@Default("You have no room.")
		@NotNull Message noRoom();

		@Default("Yui could not open a room. Ask the server's team to look at rooms.yml and conversations.yml.")
		@NotNull Message notOpened();

		@Default("That member owns a room already.")
		@NotNull Message owns();

		@Default("Pick a member of this server, not a bot.")
		@NotNull Message notMember();
	}
}
