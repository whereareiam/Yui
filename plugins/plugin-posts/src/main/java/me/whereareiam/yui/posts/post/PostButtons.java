package me.whereareiam.yui.posts.post;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.posts.entity.PostMessageEntity;
import me.whereareiam.yui.posts.message.GeneratedPostMessages;
import me.whereareiam.yui.posts.message.PostMessages;
import me.whereareiam.yui.posts.repository.PostMessageRepository;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * The buttons of a post, which find the post by the message they are under, so they work on a post posted before a
 * restart: Read in my language shows the post to the member who pressed it in their language, in a reply only they
 * see; an action button runs its action.
 */
@Component
@RequiredArgsConstructor
public class PostButtons {
	private static final PostMessages MESSAGES = new GeneratedPostMessages();

	private final @NotNull PostMessageRepository repository;
	private final @NotNull DefaultPostService posts;
	private final @NotNull PostRenderer renderer;
	private final @NotNull InteractionService interactions;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@ComponentListener(PostRenderer.TRANSLATE)
	public void onTranslate(@NotNull Fluctlight member, @NotNull ButtonInteractionEvent event) {
		post(event).ifPresentOrElse(
				kept -> event.replyEmbeds(renderer.embed(kept.getPost(), member)).setEphemeral(true).queue(),
				() -> gone(member, event)
		);
	}

	@ComponentListener(PostRenderer.ACTION)
	public void onAction(@NotNull Fluctlight member, @NotNull ButtonInteractionEvent event) {
		Optional<ActionBinding> button = post(event).flatMap(kept -> kept.button(interactions.getKey(event)));
		button.ifPresentOrElse(binding -> binding.run(ActionContext.of(member, event)), () -> gone(member, event));
	}

	private Optional<KeptPost> post(ButtonInteractionEvent event) {
		return repository.findByMessageId(event.getMessageIdLong())
				.map(PostMessageEntity::getPostId)
				.flatMap(posts::post);
	}

	private void gone(Fluctlight member, ButtonInteractionEvent event) {
		event.replyEmbeds(embeds.warning().setDescription(texts.resolve(MESSAGES.gone(), member)).build())
				.setEphemeral(true)
				.queue();
	}
}
