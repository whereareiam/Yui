package me.whereareiam.yui.common.conversation.closing;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.common.conversation.held.OpenConversation;
import me.whereareiam.yui.common.message.ConversationMessages;
import me.whereareiam.yui.common.message.GeneratedConversationMessages;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.utils.FileUpload;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/**
 * Writes a closing conversation's messages into a text file, posted as the audit entry
 * {@code conversation.transcript} (category moderation) and sent to the people whose part gets it, as its setup says. A transcript
 * that cannot be made or sent is logged; the conversation still closes.
 *
 * <p>It holds the messages of this conversation alone, from when it opened, not the channel's earlier ones, such as
 * those of an earlier onboarding in the same direct message. Each message is written as it reads: its text, then each
 * embed's title, description and fields, and the options chosen in its menus; a message with none of these is left
 * out.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConversationTranscript {
	static final String ENTRY = "conversation.transcript";
	private static final int MESSAGES = 1000;
	/**
	 * How much earlier than the conversation opened a message may be written and still be its own, for clocks that
	 * differ between Yui and Discord.
	 */
	private static final Duration DRIFT = Duration.ofSeconds(5);
	private static final String INDENT = "    ";
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
	private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm");
	private static final ConversationMessages TEXTS = new GeneratedConversationMessages();

	private final @NotNull AuditService audit;
	private final @NotNull JDA jda;
	private final @NotNull TextService texts;
	private final @NotNull Clock clock;

	@NotNull CompletableFuture<Void> send(@NotNull OpenConversation conversation) {
		boolean toAudit = conversation.getSetup().getTranscript().isAudit() && audit.isPosted(AuditCategory.MODERATION, ENTRY);
		boolean toMembers = conversation.getSetup().getTranscript().isMember();
		if (!toAudit && !toMembers) return CompletableFuture.completedFuture(null);

		return conversation.getChannel().getIterableHistory().takeWhileAsync(MESSAGES, since(conversation.getOpenedAt()))
				.thenCompose(messages -> {
					byte[] text = text(messages).getBytes(StandardCharsets.UTF_8);
					CompletableFuture<Void> audited = toAudit
							? audit.audit(AuditCategory.MODERATION, ENTRY, message(conversation, text))
							: CompletableFuture.completedFuture(null);

					return toMembers ? audited.thenCompose(ignored -> members(conversation, text)) : audited;
				})
				.exceptionally(error -> {
					log.warn("[Conversations] No transcript of the {} conversation in {}",
							conversation.getPurpose(), conversation.getChannel().getIdLong(), error);
					return null;
				});
	}

	private CompletableFuture<Void> members(OpenConversation conversation, byte[] text) {
		return CompletableFuture.allOf(readers(conversation).stream()
				.map(member -> jda.retrieveUserById(member).submit()
						.thenCompose(user -> user.openPrivateChannel().submit())
						.thenCompose(channel -> channel.sendMessage(message(conversation, text)).submit())
						.exceptionally(error -> null))
				.toArray(CompletableFuture[]::new));
	}

	private MessageCreateData message(OpenConversation conversation, byte[] text) {
		return new MessageCreateBuilder()
				.setContent(texts.resolve(TEXTS.transcript(conversation.getPurpose()))
						+ " " + String.join(" ", readers(conversation).stream().map(member -> "<@" + member + ">").toList()))
				.addFiles(FileUpload.fromData(text, fileName(conversation.getChannel().getName(), conversation.getPurpose(),
						ZonedDateTime.now(clock))))
				.build();
	}

	/**
	 * The transcript's file name: the channel's name, which says whose conversation it was, and when it closed, such
	 * as {@code room-mira-2026-12-13-1430.txt}; the purpose stands in for a name without a letter or digit.
	 */
	static @NotNull String fileName(@NotNull String channel, @NotNull String purpose, @NotNull ZonedDateTime closed) {
		String name = channel.codePoints()
				.map(point -> Character.isLetterOrDigit(point) ? Character.toLowerCase(point) : '-')
				.collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
				.toString()
				.replaceAll("-{2,}", "-")
				.replaceAll("^-|-$", "");

		return (name.isEmpty() ? purpose : name) + "-" + FILE_TIME.format(closed) + ".txt";
	}

	private static List<Long> readers(OpenConversation conversation) {
		return conversation.getPeople().entrySet().stream()
				.filter(person -> person.getValue().isTranscript())
				.map(Map.Entry::getKey)
				.toList();
	}

	/**
	 * Which messages, newest first, belong to a conversation: those written since it opened.
	 *
	 * @param opened when it opened
	 * @return whether a message is one of its own
	 */
	static @NotNull Predicate<Message> since(@NotNull Instant opened) {
		Instant from = opened.minus(DRIFT);

		return message -> !message.getTimeCreated().toInstant().isBefore(from);
	}

	/**
	 * The transcript of messages, oldest first.
	 *
	 * @param newestFirst the messages, newest first, as Discord gives them
	 * @return the text
	 */
	static @NotNull String text(@NotNull List<Message> newestFirst) {
		StringBuilder text = new StringBuilder();
		for (Message message : newestFirst.reversed()) {
			List<String> lines = lines(message);
			if (lines.isEmpty()) continue;

			text.append('[').append(TIME.format(message.getTimeCreated())).append("] ").append(message.getAuthor().getName()).append(':');
			String first = lines.getFirst();
			boolean inline = !message.getContentDisplay().isBlank();
			text.append(inline ? " " + first : "").append('\n');
			for (String line : inline ? lines.subList(1, lines.size()) : lines) text.append(INDENT).append(line).append('\n');
		}

		return text.toString();
	}

	// What a message shows: its text, its embeds and the options chosen in its menus, a line each.
	private static List<String> lines(Message message) {
		List<String> lines = new ArrayList<>();
		if (!message.getContentDisplay().isBlank()) lines.addAll(message.getContentDisplay().strip().lines().toList());
		for (MessageEmbed embed : message.getEmbeds()) lines.addAll(embed(embed));
		for (StringSelectMenu menu : message.getComponentTree().findAll(StringSelectMenu.class)) {
			List<String> chosen = menu.getOptions().stream().filter(SelectOption::isDefault).map(SelectOption::getLabel).toList();
			if (!chosen.isEmpty()) lines.add("> " + String.join(", ", chosen));
		}

		return lines;
	}

	private static List<String> embed(MessageEmbed embed) {
		List<String> lines = new ArrayList<>();
		if (embed.getTitle() != null && !embed.getTitle().isBlank()) lines.add(embed.getTitle().strip());
		String description = embed.getDescription();
		if (description != null && !description.isBlank()) lines.addAll(description.strip().lines().toList());
		for (MessageEmbed.Field field : embed.getFields())
			lines.add((field.getName() == null ? "" : field.getName() + ": ") + (field.getValue() == null ? "" : field.getValue()));

		return lines;
	}
}
