package me.whereareiam.yui.api.journey.type;

/**
 * What a {@link me.whereareiam.yui.api.journey.model.JourneySignal} stands for. Each plugin that signals its steps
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
