package cc.novoline.utils.music;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.BufferedInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;

public class WAVMusicPlayer implements IMusicPlayer {

    private URL resource;
    private Clip clip;

    @Override
    public synchronized void setup(String pathToAudio) throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        stop();
        resource = null;
        if (pathToAudio == null || pathToAudio.isEmpty()) {
            throw new FileNotFoundException("Missing audio resource path");
        }
        URL url = getClass().getResource(pathToAudio.startsWith("/") ? pathToAudio : "/" + pathToAudio);
        if (url == null) {
            throw new FileNotFoundException(pathToAudio);
        }
        clip = openClip(url);
        resource = url;
    }

    private Clip openClip(URL url) throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        Clip next = null;
        try (InputStream stream = new BufferedInputStream(url.openStream());
             AudioInputStream audio = AudioSystem.getAudioInputStream(stream)) {
            next = AudioSystem.getClip();
            next.open(audio);
            if (next.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl gain = (FloatControl) next.getControl(FloatControl.Type.MASTER_GAIN);
                gain.setValue(Math.max(gain.getMinimum(), Math.min(-15.0f, gain.getMaximum())));
            }
            next.addLineListener(this::onLineEvent);
            return next;
        } catch (Exception | Error e) {
            if (next != null) {
                next.close();
            }
            throw e;
        }
    }

    private synchronized void onLineEvent(LineEvent event) {
        // A delayed stop from a replaced clip must not close the new player.
        if (event.getType() == LineEvent.Type.STOP && event.getLine() == clip && !clip.isRunning()) {
            stop();
        }
    }

    private boolean ensureOpen() {
        if (clip == null && resource != null) {
            try {
                clip = openClip(resource);
            } catch (IOException | UnsupportedAudioFileException | LineUnavailableException e) {
                throw new IllegalStateException("Failed to reopen audio clip", e);
            }
        }
        return clip != null;
    }

    @Override
    public synchronized void play() {
        if (ensureOpen()) {
            clip.start();
        }
    }

    @Override
    public synchronized void stop() {
        if (clip != null) {
            Clip current = clip;
            clip = null;
            current.close();
        }
    }

    @Override
    public synchronized void playLooping() {
        if (ensureOpen()) {
            clip.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }
}
