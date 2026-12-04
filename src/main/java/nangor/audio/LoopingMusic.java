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
        setEnabled(enabled);
    }

    private void open() throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        try (InputStream resource = LoopingMusic.class.getResourceAsStream(RESOURCE)) {
            if (resource == null) {
                LOG.warn("Musik latar tidak ditemukan: {}", RESOURCE);
                return;
            }
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(resource))) {
                clip = AudioSystem.getClip();
                clip.open(audio);
            }
        }
    }

    synchronized void setEnabled(boolean enabled) {
        try {
            if (enabled) {
                if (clip == null) {
                    open();
                }
                if (clip != null && !clip.isRunning()) {
                    clip.setFramePosition(0);
                    clip.loop(Clip.LOOP_CONTINUOUSLY);
                }
            } else if (clip != null) {
                clip.stop();
            }
        } catch (IOException | UnsupportedAudioFileException | LineUnavailableException | RuntimeException | LinkageError e) {
            LOG.warn("Musik latar tidak dapat diputar ({})", e.getMessage());
            close();
        }
    }

    @Override
    public synchronized void close() {
        if (clip != null) {
            try {
                clip.close();
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("Pemutar musik latar tidak dapat ditutup ({})", e.getMessage());
            } finally {
                clip = null;
            }
        }
    }
}
