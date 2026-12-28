package cc.novoline.events.events;

import cc.novoline.events.events.callables.CancellableEvent;

/**
 * Fired when a sound is about to be played by the client. Cancelling it
 * suppresses the sound.
 */
public class PlaySoundEvent extends CancellableEvent {

    private final String soundName;

    public PlaySoundEvent(String soundName) {
        this.soundName = soundName;
    }

    public String getSoundName() {
        return this.soundName;
    }
}
