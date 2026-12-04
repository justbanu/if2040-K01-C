package nangor.audio;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/** Kartu suara lewat javax.sound; line dibuka saat efek pertama diputar. */
final class LineSink implements AudioSink {
    private SourceDataLine line;

    @Override
    public synchronized void play(byte[] pcm) throws LineUnavailableException {
        if (line == null) {
            AudioFormat format = new AudioFormat(SoundEffect.SAMPLE_RATE, 16, 1, true, false);
            line = AudioSystem.getSourceDataLine(format);
            line.open(format);
            line.start();
        }
        line.write(pcm, 0, pcm.length);
    }

    @Override
    public synchronized void close() {
        if (line != null) {
            line.close();
            line = null;
        }
    }
}
