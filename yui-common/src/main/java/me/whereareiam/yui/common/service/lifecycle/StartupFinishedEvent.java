package me.whereareiam.yui.common.service.lifecycle;

/**
 * Every startup task ran, the plugins' start among them. A listener that throws stops Yui's start, as a configuration
 * error does; {@link LifecycleOrchestrator} publishes it.
 */
public final class StartupFinishedEvent {
	StartupFinishedEvent() {
	}
}
