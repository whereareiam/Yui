package me.whereareiam.yui.installation.api.model.config;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Where Yui listens for the webhooks of outside services, which plugins receive through a
 * {@link me.whereareiam.yui.api.web.WebhookReceiver}. Without a port Yui listens nowhere.
 */
@Getter
@Setter
public class WebSettings {
	private @Nullable Integer port;
	private @NotNull String address;
}
