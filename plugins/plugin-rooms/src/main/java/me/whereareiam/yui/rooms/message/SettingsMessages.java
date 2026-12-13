package me.whereareiam.yui.rooms.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/settings.yml}: a room's Settings dialog, in the language of the owner who opens it.
 */
@Messages("rooms.settings")
public interface SettingsMessages {
	@NotNull NamePage name();

	@NotNull AdmissionPage admission();

	@NotNull RolesPage roles();

	@NotNull LanguagesPage languages();

	@NotNull VisibilityPage visibility();

	@NotNull DeparturePage departure();

	@Default("Apply to the room")
	@NotNull Message apply();

	@Default("Applied.")
	@NotNull Message applied();

	@Default("The most members must be a whole number from 0 to 99.")
	@NotNull Message badLimit();

	interface NamePage {
		@Default("Name and limit")
		@NotNull Message title();

		@Default("The room is called **{name}**. Change what follows the dot, and the most members it holds, with **Fill in**.")
		@NotNull Message description(@NotNull String name);

		@Default("Name after the dot")
		@NotNull Message nameField();

		@Default("Most members, 0 for no limit")
		@NotNull Message limitField();
	}

	interface AdmissionPage {
		@Default("Who may join")
		@NotNull Message title();

		@Default("Pick who may join. You, and members you invite, always may.")
		@NotNull Message description();
	}

	interface RolesPage {
		@Default("Roles")
		@NotNull Message title();

		@Default("Members who hold one of the roles you pick may join. The menu lists the roles you hold.")
		@NotNull Message description();

		@Default("You hold no role to pick. Go back and pick another rule.")
		@NotNull Message nothing();
	}

	interface LanguagesPage {
		@Default("Languages")
		@NotNull Message title();

		@Default("Members who speak one of the languages you pick, as their profile says, may join.")
		@NotNull Message description();

		@Default("This server offers no languages. Go back and pick another rule.")
		@NotNull Message nothing();
	}

	interface VisibilityPage {
		@Default("Seen by others")
		@NotNull Message title();

		@Default("Whether members who may not join still see the room.")
		@NotNull Message description();

		@Default("Seen by members who may not join")
		@NotNull Message shown();

		@Default("Hidden from members who may not join")
		@NotNull Message hidden();
	}

	interface DeparturePage {
		@Default("When you leave")
		@NotNull Message title();

		@Default("What happens to the room when you leave and others stay. The server's default is: {fallback}.")
		@NotNull Message description(@NotNull String fallback);

		@Default("Keep it mine")
		@NotNull Message keep();

		@Default("Pass it to whoever is in it longest")
		@NotNull Message passOn();

		@Default("Pass it to {member}")
		@NotNull Message passTo(@NotNull String member);

		@Default("Close it for everyone")
		@NotNull Message close();

		@Default("Ask me when I leave")
		@NotNull Message ask();
	}
}
