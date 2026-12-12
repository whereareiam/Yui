package me.whereareiam.yui.posts.model;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The files of {@code posts/}, by their path inside it without extension ({@code server}, {@code events/winter}),
 * each with its posts by name. A post's name is unique across the files, and names and paths are made of lower-case
 * letters, digits and {@code -}, since they name the posts' texts.
 */
@Getter
public class PostFiles {
	private static final Pattern NAME = Pattern.compile("[a-z0-9][a-z0-9-]*");

	private final @NotNull Map<String, Map<String, PostSettings>> files;

	/**
	 * @param files the files' posts
	 * @throws IllegalArgumentException when two files name the same post, or a name or path is not of the allowed
	 *                                  letters
	 */
	public PostFiles(@NotNull Map<String, Map<String, PostSettings>> files) {
		Map<String, String> seen = new HashMap<>();
		files.forEach((path, posts) -> {
			for (String segment : path.split("/")) check(segment, "The path posts/" + path);

			posts.keySet().forEach(name -> {
				check(name, "The post " + name + " of posts/" + path);
				String other = seen.putIfAbsent(name, path);
				if (other != null) throw new IllegalArgumentException("The post " + name + " is in posts/" + other + " and posts/" + path);
			});
		});

		this.files = Map.copyOf(files);
	}

	private static void check(String name, String what) {
		if (!NAME.matcher(name).matches()) throw new IllegalArgumentException(what + " may hold only lower-case letters, digits and -");
	}
}
