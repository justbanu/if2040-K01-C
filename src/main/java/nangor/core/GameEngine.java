package nangor.core;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BiConsumer;
import java.util.function.LongFunction;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import nangor.core.entity.Player;
import nangor.core.event.EventBus;
import nangor.core.event.EventLogger;
import nangor.core.event.GameEvent;
import nangor.core.map.MapDefinition;
import nangor.core.rules.PlayerActions;
import nangor.core.rules.Session;

/**
 * Fasad permainan: alur state, waktu, dan sinkronisasi. Aturan berada di paket rules.
 * Aman dipanggil dari beberapa thread; renderer hanya menerima {@link GameSnapshot} immutable.
 * Listener event dipanggil sambil lock dipegang sehingga tidak boleh melakukan I/O yang lama.
 */
public final class GameEngine {
    public static final long STEP_MILLIS = 10;
    private static final long STEP_NANOS = STEP_MILLIS * 1_000_000;

    private MapDefinition map;
    private final RandomGenerator random;
    private final NanoClock clock;
    private final ReentrantLock lock = new ReentrantLock();
    private final EventBus<GameEvent> events = new EventBus<>();
    private final GameFlow flow = new Flow();
    private GameState state = GameState.MENU;
    private Session session;
    private String menuMessage = "Selamat datang di Green Garden.";
    private boolean cooperative;
    private boolean kickEnabled;
    private long lastNanos;
    private long pendingNanos;

    public GameEngine(MapDefinition map, RandomGenerator random, NanoClock clock) {
        this.map = Objects.requireNonNull(map);
        this.random = Objects.requireNonNull(random);
        this.clock = Objects.requireNonNull(clock);
        lastNanos = clock.nanoTime();
        events.subscribe(new EventLogger());
    }

    public EventBus<GameEvent> events() { return events; }

    /** Memilih mode; hanya sah dari menu. */
    public void configure(boolean cooperativeMode, boolean bombKick) {
        locked(() -> {
            if (state != GameState.MENU) {
                throw new IllegalStateException("Pilih mode dari menu");
            }
            cooperative = cooperativeMode;
            kickEnabled = bombKick;
        });
    }

    /** Mengganti map untuk permainan berikutnya; hanya sah dari menu. */
    public void useMap(MapDefinition selected) {
        Objects.requireNonNull(selected);
        locked(() -> {
            if (state != GameState.MENU) {
                throw new IllegalStateException("Pilih map dari menu");
            }
            map = selected;
            session = null;
        });
    }

    public void accept(GameCommand command) {
        Objects.requireNonNull(command);
        locked(() -> {
            command.execute(this);
            if (state == GameState.PLAYING) {
                session.settle().ifPresent(this::finish);
            }
        });
    }

    /** Memajukan seluruh simulasi sesuai waktu nyata yang berlalu, dalam langkah tetap (deterministik). */
    public void pulse() {
        advance(millis -> session.tick(millis));
    }

    /** Bagian bomb dan map dari game process (F09.3); satu-satunya yang memajukan waktu pada mode paralel. */
    public void pulseWorld() {
        advance(millis -> session.tickWorld(millis));
    }

    /** Bagian enemy dan boss dari game process (F09.3). */
    public void pulseEnemies() {
        locked(() -> {
            if (state == GameState.PLAYING) {
                session.tickEnemies().ifPresent(this::finish);
            }
        });
    }

    private void advance(LongFunction<Optional<GameState>> step) {
        locked(() -> {
            long current = clock.nanoTime();
            long delta = current - lastNanos;
            if (delta < 0) {
                throw new IllegalStateException("Clock harus monotonic");
            }
            lastNanos = current;
            if (state != GameState.PLAYING) {
                return;
            }
            pendingNanos += delta;
            while (pendingNanos >= STEP_NANOS && state == GameState.PLAYING) {
                pendingNanos -= STEP_NANOS;
                step.apply(STEP_MILLIS).ifPresent(this::finish);
            }
        });
    }

    public GameState state() { return locked(() -> state); }

    public boolean cooperative() { return locked(() -> cooperative); }

    public boolean kickEnabled() { return locked(() -> kickEnabled); }

    public GameSnapshot snapshot() {
        return locked(() -> session == null
                ? SnapshotFactory.empty(state, menuMessage)
                : SnapshotFactory.of(state, session.world(), message()));
    }

    /** Hanya untuk tes pada paket ini. */
    Session session() { return session; }

    void menu(GameCommand.Action action) {
        state.handle(action, flow);
    }

    void onPlayer(int index, BiConsumer<PlayerActions, Player> action) {
        if (state == GameState.PLAYING && index < session.world().players().size()) {
            action.accept(session.actions(), session.world().players().get(index));
        }
    }

    private String message() {
        return state == GameState.MENU || state == GameState.HELP ? menuMessage : session.world().message();
    }

    private void announce(String text) {
        menuMessage = text;
        if (session != null) {
            session.world().announce(text);
        }
    }

    private void finish(GameState result) {
        state = result;
        events.publish(new GameEvent.GameEnded(result, session.world().score(), cooperative));
    }

    private void locked(Runnable action) {
        lock.lock();
        try {
            action.run();
        } finally {
            lock.unlock();
        }
    }

    private <T> T locked(Supplier<T> query) {
        lock.lock();
        try {
            return query.get();
        } finally {
            lock.unlock();
        }
    }

    private final class Flow implements GameFlow {
        @Override public void startSession() {
            try {
                session = new Session(map, random, events, cooperative, kickEnabled);
            } catch (IllegalStateException e) {
                state = GameState.MENU;
                menuMessage = e.getMessage();
                return;
            }
            pendingNanos = 0;
            lastNanos = clock.nanoTime();
            state = GameState.PLAYING;
        }

        @Override public void showHelp() { state = GameState.HELP; }

        @Override public void returnToMenu() {
            state = GameState.MENU;
            menuMessage = "Pilih 1, 2, atau 3.";
        }

        @Override public void pause() {
            state = GameState.PAUSED;
            announce("Permainan dijeda.");
        }

        @Override public void resume() {
            state = GameState.PLAYING;
            lastNanos = clock.nanoTime();
            announce("Permainan dilanjutkan.");
        }

        @Override public void exit() { state = GameState.EXIT; }

        @Override public void reject() { announce("Input tidak valid untuk menu ini."); }
    }
}
