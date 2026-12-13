package me.whereareiam.yui.feeds.route;

import me.whereareiam.conditia.model.Situation;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.feeds.api.FeedPublisher;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.condition.FeedParts;
import me.whereareiam.yui.feeds.digest.Digests;
import me.whereareiam.yui.feeds.model.FeedSettings;
import me.whereareiam.yui.feeds.post.FeedPosts;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * Routes the events sources hand Feeds, one after another in the order they came: drops those of ignored senders, then
 * goes through the routes in order and lets the first route of each channel that takes an event post it, or gather it
 * for its digest. So an event is posted at most once in a channel, and in as many channels as have a route for it.
 */
@Component
public class FeedRouter implements FeedPublisher {
	private final @NotNull ObjectProvider<FeedSettings> settings;
	private final @NotNull Routes routes;
	private final @NotNull Scheduler lane;
	private final @NotNull FeedPosts posts;
	private final @NotNull Digests digests;

	public FeedRouter(
			@NotNull ObjectProvider<FeedSettings> settings,
			@NotNull Routes routes,
			@NotNull Scheduler scheduler,
			@NotNull FeedPosts posts,
			@NotNull Digests digests
	) {
		this.settings = settings;
		this.routes = routes;
		this.lane = scheduler.serial("routes");
		this.posts = posts;
		this.digests = digests;
	}

	@Override
	public void publish(@NotNull FeedEvent event) {
		EventAction action = event.getAction();
		boolean fits = action == null ? event.getKind().getActions().isEmpty() : event.getKind().getActions().contains(action);
		if (!fits) throw new IllegalArgumentException("A " + event.getKind().getKey() + " event cannot be " + action);
		if (settings.getObject().ignores(event.getSender())) return;

		lane.run("route a " + event.getKind().getKey() + " event of " + event.getSource(), () -> route(event));
	}

	/**
	 * Posts an event in each channel whose first route that takes it is not a digest's, and gathers it for the others.
	 *
	 * @param event an event of a sender nobody ignores
	 */
	void route(@NotNull FeedEvent event) {
		Set<Long> taken = new HashSet<>();
		for (Route route : routes.all()) {
			if (taken.contains(route.getChannel()) || !route.getSettings().takes(event) || !holds(route, event)) continue;

			taken.add(route.getChannel());
			if (route.getSettings().digests(event)) digests.gather(route, event);
			else posts.post(route.getChannel(), event);
		}
	}

	private static boolean holds(Route route, FeedEvent event) {
		Verdict verdict = route.getWhen().check(Situation.of(FeedParts.EVENT, event)).toCompletableFuture().join();

		return verdict instanceof Verdict.Passed;
	}
}
