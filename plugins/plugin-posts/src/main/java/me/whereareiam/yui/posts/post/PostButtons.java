package me.whereareiam.yui.posts.post;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.ComponentListener;
import me.whereareiam.yui.api.message.Embeds;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.posts.entity.PostMessageEntity;
import me.whereareiam.yui.posts.message.GeneratedPostMessages;
import me.whereareiam.yui.posts.message.PostMessages;
import me.whereareiam.yui.posts.repository.PostMessageRepository;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Read in my language: shows a post to the member who clicked, in their language, in a reply only they see.
 */
@Component
@RequiredArgsConstructor
public class TranslateListener {
	private static final PostMessages MESSAGES = new GeneratedPostMessages();

	private final @NotNull PostMessageRepository repository;
	private final @NotNull DefaultPostService posts;
	private final @NotNull PostRenderer renderer;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	@ComponentListener(PostRenderer.TRANSLATE)
	public void onTranslate(@NotNull Fluctlight member, @NotNull ButtonInteractionEvent event) {
		repository.findByMessageId(event.getMessageIdLong())
				.map(PostMessageEntity::getPostId)
				.flatMap(posts::post)
				.ifPresentOrElse(
						post -> event.replyEmbeds(renderer.embed(post, member)).setEphemeral(true).queue(),
						() -> event.replyEmbeds(embeds.warning().setDescription(texts.resolve(MESSAGES.gone(), member)).build())
								.setEphemeral(true)
								.queue()
				);
	}
}
