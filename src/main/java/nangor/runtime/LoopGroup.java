package nangor.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import nangor.core.GameEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Sekumpulan thread berulang untuk game process paralel (F09.3). Sinkronisasi state ada pada
 * ReentrantLock milik {@link GameEngine}; saat PAUSED tiap langkah tidak mengubah apa pun.
 */
public final class LoopGroup implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(LoopGroup.class);
    private static final long WORLD_PERIOD_MILLIS = GameEngine.STEP_MILLIS;
    private static final long ENEMY_PERIOD_MILLIS = 20;
    private static final long JOIN_MILLIS = 1000;

    private final List<Thread> threads = new ArrayList<>();
    private final AtomicReference<RuntimeException> failure = new AtomicReference<>();

    /** Thread bomb-map-loop dan enemy-loop untuk satu engine. */
    public static LoopGroup simulation(GameEngine engine) {
        LoopGroup group = new LoopGroup();
        group.start("bomb-map-loop", WORLD_PERIOD_MILLIS, engine::pulseWorld);
        group.start("enemy-loop", ENEMY_PERIOD_MILLIS, engine::pulseEnemies);
        return group;
    }

    public void start(String name, long periodMillis, Runnable step) {
        Thread thread = new Thread(() -> repeat(periodMillis, step), name);
        thread.setDaemon(true);
        threads.add(thread);
        thread.start();
    }

    private void repeat(long periodMillis, Runnable step) {
        LOG.debug("Thread mulai");
        try {
            while (!Thread.currentThread().isInterrupted()) {
                step.run();
                Thread.sleep(periodMillis);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            LOG.error("Loop berhenti karena galat", e);
            failure.compareAndSet(null, e);
        }
        LOG.debug("Thread selesai");
    }

    /** Galat pertama dari salah satu loop. */
    public Optional<RuntimeException> failure() {
        return Optional.ofNullable(failure.get());
    }

    @Override
    public void close() {
        threads.forEach(Thread::interrupt);
        try {
            for (Thread thread : threads) {
                thread.join(JOIN_MILLIS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
