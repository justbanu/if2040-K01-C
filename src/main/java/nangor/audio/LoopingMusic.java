package nangor.audio;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loop pemutar musik latar yang dimuat dari resource aplikasi. */
final class LoopingMusic implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(LoopingMusic.class);
    private static final String RESOURCE = "/assets/bgm.wav";

    private Clip clip;

    LoopingMusic(boolean enabled) {
        Clip candidate = null;
        try (InputStream resource = LoopingMusic.class.getResourceAsStream(RESOURCE)) {
            if (resource == null) {
                LOG.warn("Musik latar tidak ditemukan: {}", RESOURCE);
                return;
            }
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(resource))) {
                candidate = AudioSystem.getClip();
                candidate.open(audio);
                clip = candidate;
                if (enabled) {
                    clip.loop(Clip.LOOP_CONTINUOUSLY);
                }
            }
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException e) {
            if (candidate != null) {
                candidate.close();
            }
            LOG.warn("Musik latar tidak dapat diputar ({})", e.toString());
        }
    }

    synchronized void setEnabled(boolean enabled) {
        if (clip == null) {
            return;
        }
        if (enabled) {
            if (!clip.isRunning()) {
                clip.setFramePosition(0);
                clip.loop(Clip.LOOP_CONTINUOUSLY);
            }
        } else {
            clip.stop();
        }
    }

    @Override
    public synchronized void close() {
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }
    }
}
