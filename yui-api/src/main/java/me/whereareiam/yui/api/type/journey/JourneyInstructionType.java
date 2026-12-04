package me.whereareiam.yui.api.type.journey;

/**
 * What a journey's step tells the engine to do next, carried by a
 * {@link me.whereareiam.yui.api.model.journey.JourneyInstruction}: wait for the member, go on to the next step or to a
 * named one, end the journey as completed, cancelled or failed, or ignore the signal it was handed.
 */
public enum JourneyInstructionType {
	WAIT,
	NEXT,
	GOTO,
	COMPLETE,
	CANCEL,
	FAIL,
	IGNORE
}
