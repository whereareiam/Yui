package me.whereareiam.yui.identica;

import me.whereareiam.yui.identica.account.AccountControls;
import me.whereareiam.yui.identica.link.LinkForm;
import me.whereareiam.yui.identica.login.LoginAnswers;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.InteractionHook;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.requests.restaction.WebhookMessageEditAction;
import net.dv8tion.jda.api.requests.restaction.interactions.MessageEditCallbackAction;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import net.dv8tion.jda.api.utils.messages.MessageEditData;
import org.mockito.Answers;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A member's interaction with Discord, and what its message shows after it.
 */
public final class Press {
	private final List<MessageEditData> shown = new ArrayList<>();

	private Press() {
	}

	/**
	 * @param guild whether it is pressed in the server, not in a direct message
	 */
	public static Press button(IdenticaTestbed yui, Button button, long member, boolean guild) {
		Press press = new Press();
		ButtonInteractionEvent event = press.interaction(ButtonInteractionEvent.class, member);
		String id = String.valueOf(button.getCustomId());
		when(event.getComponentId()).thenReturn(id);
		when(event.isFromGuild()).thenReturn(guild);
		doReturn(mock(MessageEditCallbackAction.class)).when(event).deferEdit();

		switch (id.substring(0, id.indexOf('#'))) {
			case "do" -> yui.bean(AccountControls.class).onButton(event);
			case "answer" -> yui.bean(LoginAnswers.class).onAnswer(event);
			case "enter" -> yui.bean(LinkForm.class).onEnter(event);
			default -> throw new AssertionError("Nothing hears " + id);
		}

		return press;
	}

	public static Press none() {
		return new Press();
	}

	public <T extends IReplyCallback> T interaction(Class<T> type, long member) {
		T event = mock(type, Answers.RETURNS_DEEP_STUBS);
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(member);
		when(user.getName()).thenReturn("moss");
		doReturn(user).when(event).getUser();
		doReturn(mock(ReplyCallbackAction.class)).when(event).deferReply(anyBoolean());

		InteractionHook hook = mock(InteractionHook.class);
		doReturn(hook).when(event).getHook();
		when(hook.editOriginal(any(MessageEditData.class))).thenAnswer(call -> {
			shown.add(call.getArgument(0));
			return mock(WebhookMessageEditAction.class);
		});
		when(hook.editOriginalEmbeds(any(MessageEmbed[].class))).thenAnswer(call -> {
			shown.add(MessageEditData.fromEmbeds((MessageEmbed) call.getArgument(0)));
			return mock(WebhookMessageEditAction.class);
		});

		return event;
	}

	public boolean changedNothing() {
		return shown.isEmpty();
	}

	public MessageEmbed embed() {
		return shown.getLast().getEmbeds().getFirst();
	}

	public List<Button> buttons() {
		return shown.getLast().getComponentTree().findAll(Button.class);
	}

	public List<String> labels() {
		return buttons().stream().map(Button::getLabel).toList();
	}

	public Button button(String label) {
		return button(buttons(), label);
	}

	public static Button button(List<Button> buttons, String label) {
		return buttons.stream().filter(button -> label.equals(button.getLabel())).findFirst()
				.orElseThrow(() -> new AssertionError("No button " + label + " among " + buttons));
	}
}
