package me.whereareiam.yui.tickets.manage.detail;

import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.tickets.api.OpenerDetail;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * What the plugins depending on {@code tickets} know of a ticket's openers, as {@link OpenerDetail} beans, which Yui
 * collects as they start and takes away as they stop.
 */
@Configuration
public class OpenerDetailCollection {
	/**
	 * @return the collection Yui fills with the dependents' details
	 */
	@Bean
	public PluginCollection<OpenerDetail> collectedOpenerDetails() {
		return new PluginCollection<>(OpenerDetail.class);
	}
}
