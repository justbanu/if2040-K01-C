package nangor.audio;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.function.Consumer;
import nangor.core.GameState;
import nangor.core.event.GameEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Observer suara. {@link #accept} dipanggil sambil lock engine dipegang, jadi hanya memasukkan efek ke
 * antrean pendek; pemutaran berjalan di thread "audio". Efek dibuang bila antrean penuh, dan suara
 * dimatikan sendiri bila perangkat audio tidak tersedia.
 */
public final class SoundPlayer implements Consumer<GameEvent>, AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(SoundPlayer.class);
    private static final int QUEUE = 4;
    private static final long JOIN_MILLIS = 500;

    private final AudioSink sink;
    private final LoopingMusic music;
    private final BlockingQueue<SoundEffect> pending = new ArrayBlockingQueue<>(QUEUE);
    private final Thread thread;
    private volatile boolean enabled;
    private volatile boolean broken;

    public SoundPlayer(AudioSink sink, boolean enabled) {
        this(sink, enabled, null);
    }

    private SoundPlayer(AudioSink sink, boolean enabled, LoopingMusic music) {
        this.sink = sink;
        this.music = music;
        this.enabled = enabled;
        thread = new Thread(this::run, "audio");
        thread.setDaemon(true);
        thread.start();
    }

    /** Pemutar yang memakai perangkat audio komputer. */
    public static SoundPlayer system(boolean enabled) {
        return new SoundPlayer(new LineSink(), enabled, new LoopingMusic(enabled));
    }

    public boolean enabled() { return enabled && !broken; }

    /** @return keadaan setelah diubah */
    public boolean toggle() {
        enabled = !enabled;
        pending.clear();
        if (music != null) {
            music.setEnabled(enabled());
        }
        return enabled();
    }

    @Override
    public void accept(GameEvent event) {
        if (enabled()) {
            pending.offer(effectFor(event));
        }
    }

    static SoundEffect effectFor(GameEvent event) {
        if (event instanceof GameEvent.BombPlaced) {
            return SoundEffect.PLACE;
        }
        if (event instanceof GameEvent.BombKicked) {
            return SoundEffect.KICK;
        }
        if (event instanceof GameEvent.BombExploded) {
            return SoundEffect.EXPLOSION;
        }
        if (event instanceof GameEvent.BossWarned) {
            return SoundEffect.BOSS_WARNING;
        }
        if (event instanceof GameEvent.EnemyDefeated) {
            return SoundEffect.ENEMY_DOWN;
        }
        if (event instanceof GameEvent.PlayerDamaged) {
            return SoundEffect.HURT;
        }
        if (event instanceof GameEvent.PowerUpCollected) {
            return SoundEffect.POWER_UP;
        }
        GameEvent.GameEnded ended = (GameEvent.GameEnded) event;
        return ended.result() == GameState.WIN ? SoundEffect.WIN : SoundEffect.LOSE;
    }

    private void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                sink.play(pending.take().pcm());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception | LinkageError e) {
            broken = true;
            LOG.warn("Suara dimatikan: perangkat audio tidak tersedia ({})", e.toString());
        }
    }

    @Override
    public void close() {
        thread.interrupt();
        try {
            thread.join(JOIN_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        sink.close();
        if (music != null) {
            music.close();
        }
    }
}
