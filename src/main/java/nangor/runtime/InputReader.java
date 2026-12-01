package nangor.runtime;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Thread terpisah yang membaca tombol dan menaruhnya di antrean untuk game loop (producer-consumer). */
public final class InputReader implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(InputReader.class);
    private final KeySource source;
    private final BlockingQueue<Integer> queue;
    private final AtomicBoolean running = new AtomicBoolean(true);

    public InputReader(KeySource source, BlockingQueue<Integer> queue) {
        this.source = source;
        this.queue = queue;
    }

    @Override
    public void run() {
        log.debug("input reader mulai");
        while (running.get()) {
            int key = source.readKey();
            if (key == KeySource.NONE) continue;
            queue.offer(key);
            if (key == KeyBindings.EOF) break;
        }
        log.debug("input reader berhenti");
    }

    public void stop() { running.set(false); }
}
