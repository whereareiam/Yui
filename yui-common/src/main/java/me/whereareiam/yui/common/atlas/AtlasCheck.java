package me.whereareiam.yui.common.atlas;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.common.atlas.file.AtlasIndex;
import me.whereareiam.yui.common.atlas.file.AtlasProvider;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Once plugins have started and brought their kinds, checks every id of {@code atlas/} against the server: a kind no
 * one knows, a kind written both singular and plural, and an id the server has nothing of that kind for are logged with
 * the file and the name.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class AtlasCheck implements LifecycleTask {
	private final @NotNull AtlasProvider files;
	private final @NotNull AtlasKinds kinds;
	private final @NotNull JDA jda;
	private final @NotNull ObjectProvider<Settings> settings;
	private final @NotNull Registry<LifecycleTask> lifecycle;

	@PostConstruct
	void register() {
		lifecycle.register(this);
	}

	@Override
	public @NotNull String getName() {
		return "CHECK_ATLAS";
	}

	@Override
	public @NotNull List<String> getDependencies() {
		return List.of("INIT_PLUGINS");
	}

	@Override
	public @NotNull CompletableFuture<Void> start() {
		String id = settings.getObject().getGuild();
		Guild guild = id == null ? null : jda.getGuildById(id);
		if (guild != null) files.get().getEntries().forEach((name, entry) -> check(guild, name, entry));

		return CompletableFuture.completedFuture(null);
	}

	private void check(Guild guild, String name, AtlasIndex.Entry entry) {
		for (Map.Entry<String, Set<Long>> written : entry.getIds().entrySet()) {
			Optional<AtlasKind> kind = kinds.find(written.getKey());
			if (kind.isEmpty()) {
				log.warn("[Atlas] atlas/{}: {} writes {}, a kind neither Yui nor a plugin knows", entry.getFile(), name, written.getKey());
				continue;
			}
			if (entry.getIds().containsKey(kind.get().singular()) && entry.getIds().containsKey(kind.get().plural()))
				log.warn("[Atlas] atlas/{}: {} writes both {} and {}; write one", entry.getFile(), name, kind.get().singular(),
						kind.get().plural());

			for (long id : written.getValue())
				if (kind.get().describe(guild, id).isEmpty())
					log.warn("[Atlas] atlas/{}: {} → {} is no {} of the server", entry.getFile(), name, id, kind.get().singular());
		}
	}
}
