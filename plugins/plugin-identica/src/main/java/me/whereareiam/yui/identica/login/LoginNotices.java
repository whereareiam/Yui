package me.whereareiam.yui.identica.login;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.message.DirectNotes;
import me.whereareiam.yui.identica.connection.model.NetworkEvent;
import me.whereareiam.yui.identica.look.LoginLook;
import me.whereareiam.yui.identica.protocol.model.LoginNotice;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Tells members in a direct message that their account logged in, with a button for when it was not them. A member who
 * takes no direct messages is not told.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginNotices {
	private final @NotNull DirectNotes notes;
	private final @NotNull LoginLook look;

	@EventListener
	public void onTold(@NotNull NetworkEvent.Told told) {
		if (!(told.message() instanceof LoginNotice login)) return;

		notes.send(login.getUser(), look.notice(told.network(), login)).exceptionally(unreachable -> {
			log.debug("[Identica] Could not tell a member of a login", unreachable);
			return null;
		});
	}
}
