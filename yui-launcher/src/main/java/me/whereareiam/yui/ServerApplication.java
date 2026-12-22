package me.whereareiam.yui;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * The context of one server: Yui's implementation, {@code common} and what the adapters do for a server. It never scans
 * {@code api}: the configurations there ({@code PluginBeans}, {@code PluginTables}) belong in a plugin's context, which
 * {@code @Plugin} and {@code @Tables} import them into.
 */
@EnableAsync
@SpringBootApplication(scanBasePackages = {
		"me.whereareiam.yui.common",
		"me.whereareiam.yui.adapter.command",
		"me.whereareiam.yui.adapter.plugin",
		"me.whereareiam.yui.adapter.database.server"
})
class ServerApplication {
}
