package me.whereareiam.yui.common.update;

import com.sun.net.httpserver.HttpServer;
import me.whereareiam.yui.api.model.update.UpdateSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * GitHubProvider against a local server that answers as GitHub's API does, with fields the provider does not read.
 */
class GitHubProviderTest {
	private static final UpdateSource SOURCE = UpdateSource.builder().provider("github").id("whereareiam/Yui").build();

	private HttpServer server;

	@BeforeEach
	void start() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		answer("/repos/whereareiam/Yui/releases/latest", "{\"tag_name\": \"v1.2.0\", \"name\": \"Yui 1.2.0\", \"draft\": false}");
		answer("/repos/whereareiam/Yui/releases", "[{\"tag_name\": \"v1.2.0\", \"prerelease\": false}, "
				+ "{\"tag_name\": \"1.2.1-dev.3+a92e014\", \"prerelease\": true}, "
				+ "{\"tag_name\": \"1.2.1-dev.2+0534015\", \"prerelease\": true}]");
		server.start();
		System.setProperty("yui.update.github.base-url", "http://127.0.0.1:" + server.getAddress().getPort());
	}

	@AfterEach
	void stop() {
		System.clearProperty("yui.update.github.base-url");
		server.stop(0);
	}

	@Test
	void theLatestRelease_IsItsTag() throws IOException {
		assertEquals(Optional.of("v1.2.0"), new GitHubProvider().fetchLatest(SOURCE));
	}

	@Test
	void theNewestPreRelease_IsTheFirstOneListed() throws IOException {
		assertEquals(Optional.of("1.2.1-dev.3+a92e014"), new GitHubProvider().fetchLatestPreRelease(SOURCE));
	}

	private void answer(String path, String body) {
		server.createContext(path, exchange -> {
			byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(200, bytes.length);
			exchange.getResponseBody().write(bytes);
			exchange.close();
		});
	}
}
