package me.whereareiam.yui.common.permission;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.model.Situation;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.yui.api.permission.Actor;
import me.whereareiam.yui.api.permission.Location;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.service.HomeGuild;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.interactions.Interaction;
import net.dv8tion.jda.api.requests.ErrorResponse;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.UnaryOperator;

/**
 * Builds the actor of a check once for every caller: the user (asked of Discord without waiting when only their id is
 * known), their membership of Yui's guild (the one at hand when it is of Yui's guild, else Discord's cache, else asked
 * of Discord without waiting) and their fluctlight, then has the place check the situation, with where they act, for
 * a message or an interaction, and the parts a caller adds to it.
 */
@Service
@RequiredArgsConstructor
public class DefaultRequirementChecks implements RequirementChecks {
	private final @NotNull HomeGuild home;
	private final @NotNull FluctlightService fluctlights;

	@Override
	public @NotNull CompletableFuture<Verdict> check(@NotNull DeferredPlace place, @NotNull Member member) {
		return actor(member.getUser(), member).thenCompose(actor -> check(place, Situation.of(PermissionParts.ACTOR, actor)));
	}

	@Override
	public @NotNull CompletableFuture<Verdict> check(@NotNull DeferredPlace place, long member) {
		Guild guild = home.guild();
		if (guild == null) return CompletableFuture.failedFuture(new IllegalStateException("Yui is not in its guild"));

		Member cached = guild.getMemberById(member);
		CompletableFuture<Actor> actor = cached != null
				? actor(cached.getUser(), cached)
				: guild.getJDA().retrieveUserById(member).submit().thenCompose(user -> actor(user, null));

		return actor.thenCompose(found -> check(place, Situation.of(PermissionParts.ACTOR, found)));
	}

	@Override
	public @NotNull CompletableFuture<Verdict> check(
			@NotNull DeferredPlace place,
			@NotNull Message message,
			@NotNull UnaryOperator<Situation> parts
	) {
		Member member = message.isFromGuild() ? message.getMember() : null;

		return actor(message.getAuthor(), member)
				.thenCompose(actor -> check(place, parts.apply(Situation.of(PermissionParts.ACTOR, actor)
						.and(PermissionParts.LOCATION, Location.of(message)))));
	}

	@Override
	public @NotNull CompletableFuture<Verdict> check(@NotNull DeferredPlace place, @NotNull Interaction interaction) {
		return actor(interaction.getUser(), interaction.getMember()).thenCompose(actor -> check(place,
				Situation.of(PermissionParts.ACTOR, actor).and(PermissionParts.LOCATION, Location.of(interaction))));
	}

	private static CompletableFuture<Verdict> check(DeferredPlace place, Situation situation) {
		return place.check(situation).toCompletableFuture();
	}

	private CompletableFuture<Actor> actor(User user, @Nullable Member known) {
		return membership(user, known).thenApply(member -> new Actor(user, member, fluctlights.get(user)));
	}

	// The user's membership of Yui's guild, or none when they are not in it.
	private CompletableFuture<@Nullable Member> membership(User user, @Nullable Member known) {
		Guild guild = home.guild();
		if (guild == null) return CompletableFuture.completedFuture(null);
		if (known != null && home.is(known.getGuild())) return CompletableFuture.completedFuture(known);

		Member cached = guild.getMember(user);
		if (cached != null) return CompletableFuture.completedFuture(cached);

		return guild.retrieveMember(user).submit().exceptionally(DefaultRequirementChecks::absent);
	}

	private static @Nullable Member absent(Throwable failure) {
		Throwable cause = failure instanceof CompletionException ? failure.getCause() : failure;
		if (cause instanceof ErrorResponseException error && error.getErrorResponse() == ErrorResponse.UNKNOWN_MEMBER) return null;

		throw new CompletionException(cause);
	}
}
