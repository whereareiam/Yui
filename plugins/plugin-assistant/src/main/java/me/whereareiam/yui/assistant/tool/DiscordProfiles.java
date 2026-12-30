package me.whereareiam.yui.assistant.tool;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.feature.profile.ProfileSource;
import me.whereareiam.parley.feature.profile.model.Profile;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FluctlightService;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.Role;
import org.jetbrains.annotations.NotNull;

import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * What Yui knows about the author of a message, the members it mentions, or a single matching member in the guild:
 * their languages, when they joined, their roles and when their account was made. Ambiguous names return nothing.
 */
@RequiredArgsConstructor
public final class DiscordProfiles implements ProfileSource {
	/**
	 * How the model names the author of the message.
	 */
	private static final String SPEAKER = "speaker";

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

	private final @NotNull Message message;
	private final @NotNull FluctlightService fluctlights;

	@Override
	public @NotNull Optional<Profile> profile(@NotNull Exchange exchange, @NotNull String who) {
		return member(who).map(this::profile);
	}

	private Optional<Member> member(String who) {
		if (who.equalsIgnoreCase(SPEAKER)) return Optional.ofNullable(message.getMember());

		String wanted = who.startsWith("@") ? who.substring(1) : who;
		if (wanted.isBlank()) return Optional.empty();

		Optional<Member> mentioned = message.getMentions().getMembers().stream()
				.filter(member -> matches(member, wanted))
				.findFirst();
		if (mentioned.isPresent()) return mentioned;
		if (!message.isFromGuild()) return Optional.empty();

		List<Member> found = message.getGuild().getMembers().stream()
				.filter(member -> matches(member, wanted))
				.limit(2)
				.toList();

		return found.size() == 1 ? Optional.of(found.getFirst()) : Optional.empty();
	}

	private static boolean matches(Member member, String wanted) {
		return member.getEffectiveName().equalsIgnoreCase(wanted)
				|| member.getUser().getName().equalsIgnoreCase(wanted)
				|| member.getId().equals(wanted);
	}

	private Profile profile(Member member) {
		Map<String, String> facts = new LinkedHashMap<>();
		fluctlights.get(member.getIdLong()).ifPresent(fluctlight -> facts.put("languages", languages(fluctlight)));
		facts.put("joined the server", member.getTimeJoined().format(DATE));
		facts.put("account made", member.getUser().getTimeCreated().format(DATE));
		String roles = member.getRoles().stream().map(Role::getName).collect(Collectors.joining(", "));
		facts.put("roles", roles.isEmpty() ? "none" : roles);

		return new Profile(member.getEffectiveName(), facts);
	}

	private static String languages(Fluctlight fluctlight) {
		String others = fluctlight.getAdditionalLanguages().stream()
				.map(locale -> locale.getLanguageName())
				.collect(Collectors.joining(", "));

		return fluctlight.getPrimaryLanguage().getLanguageName() + " (primary)" + (others.isEmpty() ? "" : ", " + others);
	}
}
