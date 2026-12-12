package me.whereareiam.yui.posts.post;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.RecordingActionService;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.PluginInteractionService;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.common.service.DefaultInteractionService;
import me.whereareiam.yui.common.service.interaction.ComponentAccess;
import me.whereareiam.yui.common.service.interaction.ComponentBindings;
import me.whereareiam.yui.common.service.interaction.ComponentCreation;
import me.whereareiam.yui.common.service.interaction.InteractionHandlers;
import me.whereareiam.yui.posts.api.model.Post;
import me.whereareiam.yui.posts.api.type.PostKind;
import me.whereareiam.yui.posts.entity.PostMessageEntity;
import me.whereareiam.yui.posts.repository.PostMessageRepository;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.MessageTopLevelComponentUnion;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.interactions.ReplyCallbackAction;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A post's buttons: bound at the place the post is written, drawn as keyed buttons that need nothing kept, and found
 * again from the message and the key when pressed, as after a restart.
 */
class PostButtonsTest {
	private static final String PLACE = "plugins/posts/posts/server: guide";
	private static final long MESSAGE = 7L;

	private final RecordingActionService actions = new RecordingActionService();
	private final InteractionService interactions = interactions();
	private final PostRenderer renderer = new PostRenderer(new KeyTextService(), new PlainEmbeds(), interactions);
	private final PostMessages repository = new PostMessages();
	// Yui sees no channel, so a post is kept and never sent.
	private final DefaultPostService posts = new DefaultPostService(new PostPublisher(mock(JDA.class), repository, renderer), actions);
	private final PostButtons buttons = new PostButtons(repository, posts, renderer, interactions, new KeyTextService(), new PlainEmbeds());

	@Test
	void keep_BindsEachButtonWhereThePostIsWritten() {
		posts.keep(post(2, false), PLACE);

		assertEquals(List.of(PLACE + ".buttons[0]", PLACE + ".buttons[1]"),
				actions.getBindings().stream().map(RecordingActionService.Recorded::getPlace).toList());
	}

	@Test
	void keep_LetsGoOfTheButtonsOfThePostItReplaces() {
		posts.keep(post(1, false), PLACE);
		posts.keep(post(1, false), PLACE);

		assertTrue(actions.getBindings().getFirst().isClosed());
	}

	@Test
	void drop_LetsGoOfItsButtons() {
		posts.keep(post(1, false), PLACE);
		posts.drop("guide");

		assertTrue(actions.getBindings().getFirst().isClosed());
	}

	@Test
	void keep_RefusesMoreButtonsThanAMessageHolds() {
		IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, () -> posts.keep(post(25, true), PLACE));

		assertTrue(refused.getMessage().startsWith(PLACE + ".buttons"));
		assertTrue(actions.getBindings().isEmpty());
	}

	@Test
	void message_DrawsTheActionsInTheirOrder_ThenTranslate_FiveToARow() {
		posts.keep(post(6, true), PLACE);

		MessageCreateData message = renderer.message(posts.post("guide").orElseThrow());

		List<List<String>> rows = message.getComponents().stream()
				.map(MessageTopLevelComponentUnion::asActionRow)
				.map(row -> row.getButtons().stream().map(Button::getCustomId).toList())
				.toList();
		assertEquals(List.of(
				List.of("posts:action#0", "posts:action#1", "posts:action#2", "posts:action#3", "posts:action#4"),
				List.of("posts:action#5", "posts:translate")
		), rows);
		assertEquals("label-0", message.getComponents().getFirst().asActionRow().getButtons().getFirst().getLabel());
	}

	@Test
	void pressing_FindsTheButtonByItsMessageAndKey() {
		posts.keep(post(2, false), PLACE);
		repository.save(new PostMessageEntity("guide", 1L, MESSAGE, null));

		buttons.onAction(member(), press("posts:action#1"));

		assertTrue(actions.getBindings().get(0).getPresses().isEmpty());
		assertEquals(1, actions.getBindings().get(1).getPresses().size());
	}

	@Test
	void pressing_AButtonThePostNoLongerHas_SaysItIsGone() {
		posts.keep(post(1, false), PLACE);
		repository.save(new PostMessageEntity("guide", 1L, MESSAGE, null));
		ButtonInteractionEvent event = press("posts:action#3");
		ReplyCallbackAction reply = mock(ReplyCallbackAction.class);
		when(event.replyEmbeds(any(MessageEmbed.class))).thenReturn(reply);
		when(reply.setEphemeral(true)).thenReturn(reply);

		buttons.onAction(member(), event);

		verify(reply).setEphemeral(true);
		assertTrue(actions.getBindings().getFirst().getPresses().isEmpty());
	}

	private static Post post(int buttons, boolean translate) {
		return Post.builder()
				.id("guide")
				.channel(1L)
				.kind(PostKind.KEPT)
				.translate(translate)
				.title(Message.of("title"))
				.description(Message.of("description"))
				.image(Message.of("https://example.com/winter.png"))
				.buttons(IntStream.range(0, buttons)
						.mapToObj(index -> ActionButton.builder().action("tickets:open").label(Message.of("label-" + index)).build())
						.toList())
				.build();
	}

	private static ButtonInteractionEvent press(String componentId) {
		ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
		when(event.getMessageIdLong()).thenReturn(MESSAGE);
		when(event.getComponentId()).thenReturn(componentId);
		when(event.getMessageChannel()).thenReturn(mock(MessageChannelUnion.class));

		return event;
	}

	private static Fluctlight member() {
		return Fluctlight.builder().user(mock(User.class)).primaryLanguage(DiscordLocale.ENGLISH_US).build();
	}

	/** The rows of {@code posts_messages}, in memory. */
	private static final class PostMessages implements PostMessageRepository {
		private final Map<String, PostMessageEntity> rows = new HashMap<>();

		@Override
		public Optional<PostMessageEntity> findById(String postId) {
			return Optional.ofNullable(rows.get(postId));
		}

		@Override
		public Optional<PostMessageEntity> findByMessageId(long messageId) {
			return rows.values().stream().filter(row -> row.getMessageId() == messageId).findFirst();
		}

		@Override
		public List<PostMessageEntity> findAll() {
			return List.copyOf(rows.values());
		}

		@Override
		public PostMessageEntity save(PostMessageEntity message) {
			rows.put(message.getPostId(), message);

			return message;
		}

		@Override
		public void deleteById(String postId) {
			rows.remove(postId);
		}
	}

	private static InteractionService interactions() {
		ComponentBindings bindings = new ComponentBindings();
		ComponentCreation creation = new ComponentCreation(bindings);
		InteractionService yui = new DefaultInteractionService(mock(JDA.class), handlers(bindings), bindings, creation);

		return new PluginInteractionService("posts", yui);
	}

	private static InteractionHandlers handlers(ComponentBindings bindings) {
		return new InteractionHandlers(new ComponentAccess(bindings, new RecordingReplies()));
	}
}
