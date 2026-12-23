package me.whereareiam.yui.assistant.behaviour;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.feature.Contribution;
import me.whereareiam.yui.api.command.CommandService;
import me.whereareiam.yui.api.message.TextService;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * What an agent knows of Yui's commands, its own and its plugins': those {@code /help} lists, each with its description
 * in the member's language and whether the member may use it where they wrote. They are read for every message, so a
 * command of a plugin that just started is known at once.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class CommandsFeature implements AgentFeature {
	/**
	 * What stands above the commands.
	 */
	static final String INTRODUCTION = "Your commands in this server, which people type themselves; you cannot run them. They are "
			+ "all the commands you have: never make up another, or what one does beyond what stands here.";

	private final @NotNull List<Known> commands;

	/**
	 * Reads the commands for the author of a message.
	 *
	 * @param commands Yui's commands
	 * @param texts    Yui's texts, which describe them
	 * @param message  the message
	 * @return completes with the feature once each command's requirements were checked
	 */
	public static @NotNull CompletableFuture<CommandsFeature> of(@NotNull CommandService commands, @NotNull TextService texts,
																 @NotNull Message message) {
		long member = message.getAuthor().getIdLong();
		List<CompletableFuture<Known>> known = commands.listed().stream()
				.map(command -> commands.mayUse(command.getId(), message)
						.thenApply(may -> new Known(command.getPath(), texts.resolve(command.getTexts().description(), member), may)))
				.toList();

		return CompletableFuture.allOf(known.toArray(CompletableFuture[]::new))
				.thenApply(done -> new CommandsFeature(known.stream().map(CompletableFuture::join).toList()));
	}

	@Override
	public @NotNull Contribution contribute(@NotNull Exchange exchange) {
		if (commands.isEmpty()) return new Contribution(List.of(), List.of());

		return new Contribution(List.of(INTRODUCTION + "\n" + lines(commands)), List.of());
	}

	/**
	 * The commands the member may use.
	 *
	 * @return each as {@code /path: description}
	 */
	public @NotNull List<String> usable() {
		return commands.stream().filter(Known::may).map(Known::text).toList();
	}

	private static String lines(List<Known> commands) {
		return commands.stream()
				.map(command -> "- " + command.text() + (command.may() ? "" : " (the member who wrote the last message may not use it)"))
				.collect(Collectors.joining("\n"));
	}

	private record Known(String path, String description, boolean may) {
		private String text() {
			return "/" + path + ": " + description;
		}
	}
}
