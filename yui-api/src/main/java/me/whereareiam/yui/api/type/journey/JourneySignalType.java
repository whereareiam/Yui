package me.whereareiam.yui.api.type.journey;

/**
 * What a {@link me.whereareiam.yui.api.model.journey.JourneySignal} stands for. Each plugin that signals its steps
 * owns a closed set of its own, an enum implementing this type, and a step tells the signals it hears apart by
 * comparing with those constants:
 *
 * <pre>{@code
 * enum TopicsSignal implements JourneySignalType {
 *     DONE
 * }
 *
 * return signal.getType() == TopicsSignal.DONE ? JourneyInstruction.next() : JourneyInstruction.waitForSignal();
 * }</pre>
 */
public interface JourneySignalType {
}
