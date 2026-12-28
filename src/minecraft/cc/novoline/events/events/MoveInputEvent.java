package cc.novoline.events.events;

import cc.novoline.events.events.callables.CancellableEvent;

/**
 * Fired at the start of {@code MovementInputFromOptions#updatePlayerMoveState}.
 * Cancelling it zeroes the movement input for this tick.
 */
public class MoveInputEvent extends CancellableEvent {
}
