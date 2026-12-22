package me.whereareiam.yui;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.SchemaDataSource;
import me.whereareiam.yui.adapter.database.server.ServerSchemaConfiguration;
import me.whereareiam.yui.adapter.plugin.PluginLoads;
import me.whereareiam.yui.api.persistence.core.fluctlight.FluctlightPersistence;
import me.whereareiam.yui.api.persistence.core.fluctlight.LanguagePersistence;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.api.type.DatabaseType;
import me.whereareiam.yui.installation.api.DirectMessages;
import me.whereareiam.yui.installation.api.Installation;
import me.whereareiam.yui.installation.api.model.Server;
import me.whereareiam.yui.installation.server.ServerSpace;
import net.dv8tion.jda.api.JDA;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;

import java.nio.file.Path;
import java.util.List;

/**
 * Opens a server's space as a Spring application of its own, {@link ServerApplication}. It is no child of the
 * installation's context: a server collects its beans by their type, and would find the installation's among them. What
 * servers share is handed to each by name instead, and that list is all a server has of the installation.
 */
@Component
@RequiredArgsConstructor
class ServerContexts implements ServerSpace.Opening {
	private final @NotNull ApplicationContext installation;
	private final @NotNull ConfigurableEnvironment environment;

	@Override
	public @NotNull ServerSpace open(@NotNull Server server) {
		SpringApplication application = new SpringApplication(ServerApplication.class);
		application.setWebApplicationType(WebApplicationType.NONE);
		application.setBannerMode(Banner.Mode.OFF);
		application.setEnvironment(environment(server));

		// The installation set up the logging and closes every server as it stops.
		application.setListeners(List.of());
		application.setRegisterShutdownHook(false);
		application.setLogStartupInfo(false);

		ApplicationContextInitializer<GenericApplicationContext> sharing = context -> share(context, server);
		application.addInitializers(sharing);

		return new ServerContext(server, application.run());
	}

	private ConfigurableEnvironment environment(Server server) {
		StandardEnvironment own = new StandardEnvironment();
		own.merge(environment);
		if (server.isHost()) own.addActiveProfile(Installation.HOST);

		return own;
	}

	private void share(GenericApplicationContext context, Server server) {
		// A bean of the context itself, so that its work ends with the context, also with one that cannot start.
		context.registerBean("scheduler", Scheduler.Scope.class, () -> installation.getBean(Scheduler.class).scope(server.getName()));

		ConfigurableListableBeanFactory beans = context.getBeanFactory();
		beans.registerSingleton("server", server);
		beans.registerSingleton("dataPath", installation.getBean("dataPath", Path.class));

		beans.registerSingleton("jda", installation.getBean(JDA.class));
		beans.registerSingleton("installation", installation.getBean(Installation.class));
		beans.registerSingleton("directMessages", installation.getBean(DirectMessages.class));
		beans.registerSingleton("pluginLoads", installation.getBean(PluginLoads.class));
		beans.registerSingleton("fluctlightPersistence", installation.getBean(FluctlightPersistence.class));
		beans.registerSingleton("languagePersistence", installation.getBean(LanguagePersistence.class));

		beans.registerSingleton("databaseType", installation.getBean(DatabaseType.class));
		beans.registerSingleton(ServerSchemaConfiguration.OWN_SCHEMA, installation.getBean(SchemaDataSource.class));
		beans.registerSingleton(Installation.TRANSACTIONS,
				installation.getBean(Installation.TRANSACTIONS, PlatformTransactionManager.class));
	}
}
