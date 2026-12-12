package me.whereareiam.yui.posts.post;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.posts.Posts;
import me.whereareiam.yui.posts.api.model.Post;
import me.whereareiam.yui.posts.config.PostFilesProvider;
import me.whereareiam.yui.posts.entity.PostMessageEntity;
import me.whereareiam.yui.posts.model.PostSettings;
import me.whereareiam.yui.posts.repository.PostMessageRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * The posts of the files in {@code posts/}: kept when the plugin starts and taken again on every {@code /reload}. A
 * post taken out of the files has its message deleted. Their ids are their names; a plugin's posts are qualified with
 * its id, so they are never mistaken for a post taken out of the files. A post's problems, such as a button that names
 * no action, are named by its file and its name.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FilePosts implements Reloadable {
	private final @NotNull PostFilesProvider files;
	private final @NotNull DefaultPostService posts;
	private final @NotNull PostMessageRepository repository;
	private final @NotNull Registry<Reloadable> reloadables;
	private final @NotNull Atlas atlas;

	@PostConstruct
	void register() {
		reloadables.register(this);
	}

	@PreDestroy
	void unregister() {
		reloadables.unregister(this);
	}

	@Override
	public void reload() {
		sync();
	}

	/**
	 * Keeps every post of the files, and drops the ones taken out of them.
	 */
	public void sync() {
		Set<String> names = new HashSet<>();
		files.get().getFiles().forEach((path, filePosts) -> filePosts.forEach((name, settings) -> {
			names.add(name);
			posts.keep(post(path, name, settings), "plugins/posts/posts/" + path + ": " + name);
		}));

		repository.findAll().stream()
				.map(PostMessageEntity::getPostId)
				.filter(Objects::nonNull)
				.filter(id -> id.indexOf(':') < 0 && !names.contains(id))
				.forEach(posts::drop);
		log.info("[Posts] Keeping {} posts of posts/", names.size());
	}

	private Post post(String path, String name, PostSettings settings) {
		String texts = Posts.ID + ".posts." + path.replace('/', '.') + "." + name;
		List<ActionButton> buttons = new ArrayList<>();
		List<PostSettings.ButtonSettings> actions = settings.getButtons();
		for (int index = 0; index < actions.size(); index++) {
			PostSettings.ButtonSettings button = actions.get(index);
			buttons.add(ActionButton.builder()
					.action(button.getAction())
					.with(button.getWith())
					.requires(button.getRequires())
					.label(Message.of(texts + ".buttons." + index))
					.build());
		}

		return Post.builder()
				.id(name)
				.channel(atlas.id(settings.getChannel()))
				.kind(settings.getKind())
				.translate(settings.isTranslate())
				.style(settings.getStyle())
				.title(Message.of(texts + ".title"))
				.description(Message.of(texts + ".description"))
				.image(Message.of(texts + ".image"))
				.newest(new Post.Newest(settings.getNewest().getAfter(), settings.getNewest().getQuiet()))
				.buttons(buttons)
				.build();
	}
}
