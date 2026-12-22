package me.whereareiam.yui.tickets.manage.detail;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.plugin.collection.CollectedBean;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.tickets.api.OpenerDetail;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What other plugins tell a ticket's helpers about its openers, as fields of Manage: one for each {@link OpenerDetail}
 * that knows something, with a line for each opener it knows it of.
 */
@Component
@RequiredArgsConstructor
public class OpenerDetails {
	private final @NotNull PluginCollection<OpenerDetail> details;
	private final @NotNull TextService texts;

	/**
	 * @param openers the ticket's openers, by user id
	 * @param reader  the helper who reads them
	 * @return the fields, none when no plugin knows anything of the openers
	 */
	public @NotNull List<MessageEmbed.Field> of(@NotNull Set<Long> openers, @NotNull Fluctlight reader) {
		return details.all().stream()
				.map(CollectedBean::getBean)
				.flatMap(detail -> field(detail, openers, reader).stream())
				.toList();
	}

	private Optional<MessageEmbed.Field> field(OpenerDetail detail, Set<Long> openers, Fluctlight reader) {
		List<String> lines = openers.stream()
				.sorted()
				.flatMap(opener -> detail.value(opener, reader).map(value -> User.fromId(opener).getAsMention() + " " + value).stream())
				.toList();
		if (lines.isEmpty()) return Optional.empty();

		return Optional.of(new MessageEmbed.Field(texts.resolve(detail.name(), reader), String.join("\n", lines), false));
	}
}
