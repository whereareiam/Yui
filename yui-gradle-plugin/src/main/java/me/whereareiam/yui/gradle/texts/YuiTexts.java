package me.whereareiam.yui.gradle.texts;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPlugin;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.language.base.plugins.LifecycleBasePlugin;

import java.util.List;
import java.util.Map;

/**
 * {@code me.whereareiam.yui.texts}: how a module of Yui or a plugin declares its texts and ships them. It compiles with
 * Semantica's processor, which writes the defaults of {@code @Messages} in English, and checks with
 * {@code verifyTexts} that the texts the module ships for other locales, under
 * {@code src/main/resources/META-INF/semantica/<locale>/}, match those defaults.
 */
public class YuiTexts implements Plugin<Project> {
	/** The locale the processor writes the defaults in. */
	static final String DEFAULT_LOCALE = "en-US";

	private static final List<String> ARGUMENTS = List.of("-parameters", "-Asemantica.locale=" + DEFAULT_LOCALE);

	/** What Discord shows of a command, Yui's or a plugin's: its description and each argument's, at most 100 characters. */
	private static final Map<String, Integer> DISCORD = Map.of(
			"(.+\\.)?commands\\.[^.]+\\.description", 100,
			"(.+\\.)?commands\\.[^.]+\\.variables\\.[^.]+", 100
	);

	@Override
	public void apply(Project project) {
		project.getPluginManager().apply(JavaPlugin.class);
		project.getDependencies().add("annotationProcessor", YuiLibraries.semanticaProcessor());
		project.getDependencies().add("testAnnotationProcessor", YuiLibraries.semanticaProcessor());
		project.getTasks().withType(JavaCompile.class).configureEach(compile -> {
			List<String> arguments = compile.getOptions().getCompilerArgs();
			ARGUMENTS.stream().filter(argument -> !arguments.contains(argument)).forEach(arguments::add);
		});

		TaskProvider<JavaCompile> compile = project.getTasks().named(JavaPlugin.COMPILE_JAVA_TASK_NAME, JavaCompile.class);
		TaskProvider<VerifyTexts> verify = project.getTasks().register("verifyTexts", VerifyTexts.class, task -> {
			task.setGroup(LifecycleBasePlugin.VERIFICATION_GROUP);
			task.setDescription("Checks that the texts shipped for other locales match the declared defaults.");
			task.getDefaults().set(compile.flatMap(it -> it.getDestinationDirectory().dir("META-INF/semantica/" + DEFAULT_LOCALE)));
			task.getShipped().set(project.getLayout().getProjectDirectory().dir("src/main/resources/META-INF/semantica"));
			task.getLimits().set(DISCORD);
			task.getReport().set(project.getLayout().getBuildDirectory().file("verify-texts/report.txt"));
		});
		project.getTasks().named(LifecycleBasePlugin.CHECK_TASK_NAME, check -> check.dependsOn(verify));
	}
}
