package nangor.runtime;

import java.util.Queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import nangor.core.EventBus;
import nangor.core.GameEngine;
import nangor.core.GameEvent;
import nangor.core.GameState;
import nangor.core.Renderer;
import nangor.core.ScoreBoard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Game loop fixed-step. Thread yang terlibat: {@code input-reader} (baca tombol), {@code game-loop} (satu-satunya yang
 * menyentuh engine), dan {@code io-writer} (menyimpan skor agar disk tidak menahan frame). Hasil dari thread lain
 * dikembalikan ke game loop lewat antrean {@code inbox}, jadi engine tidak butuh lock.
 */
public final class GameLoop {
    private static final Logger log = LoggerFactory.getLogger(GameLoop.class);

    private final GameEngine engine;
    private final Renderer renderer;
    private final KeySource keySource;
    private final ScoreBoard scoreBoard;
    private final long tickMillis;
    private final BlockingQueue<Integer> inputQueue;
    private final Queue<Runnable> inbox = new ConcurrentLinkedQueue<>();
    private final ExecutorService ioWriter = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "io-writer");
        t.setDaemon(true);
        return t;
    });
    private volatile boolean running;
    private InputReader inputReader;
    private Thread loopThread;
    private Runnable mapMakerLauncher = () -> engine().setError("Map Maker tidak tersedia di mode ini.");

    public GameLoop(GameEngine engine, Renderer renderer, KeySource keySource, ScoreBoard scoreBoard,
                    EventBus<GameEvent> bus, BlockingQueue<Integer> inputQueue, long tickMillis) {
        this.engine = engine;
        this.renderer = renderer;
        this.keySource = keySource;
        this.scoreBoard = scoreBoard;
        this.inputQueue = inputQueue;
        this.tickMillis = tickMillis;
        bus.subscribe(this::onEvent);
        engine.setHighScores(scoreBoard.top(), 0);
    }

    public GameLoop(GameEngine engine, Renderer renderer, KeySource keySource, ScoreBoard scoreBoard,
                    EventBus<GameEvent> bus, long tickMillis) {
        this(engine, renderer, keySource, scoreBoard, bus, new LinkedBlockingQueue<>(), tickMillis);
    }

    private GameEngine engine() { return engine; }

    public void setMapMakerLauncher(Runnable launcher) { this.mapMakerLauncher = launcher; }

    /** Dipanggil dari thread engine saat event terjadi. */
    private void onEvent(GameEvent e) {
        if (e instanceof GameEvent.ExitRequested) {
            stop();
        } else if (e instanceof GameEvent.MapMakerRequested) {
            mapMakerLauncher.run();
        } else if (e instanceof GameEvent.GameEnded end) {
            ioWriter.submit(() -> {
                int rank = scoreBoard.record(end.score());
                inbox.add(() -> engine.setHighScores(scoreBoard.top(), rank));
            });
        }
    }

    /** Memulai thread input dan thread loop, lalu langsung kembali. */
    public void start() {
        running = true;
        if (keySource != null) { // GUI mengisi antrean sendiri dari thread EDT, jadi tidak butuh thread pembaca
            inputReader = new InputReader(keySource, inputQueue);
            Thread input = new Thread(inputReader, "input-reader");
            input.setDaemon(true);
            input.start();
        }
        loopThread = new Thread(this::run, "game-loop");
        loopThread.start();
    }

    public void await() throws InterruptedException {
        if (loopThread != null) loopThread.join();
    }

    public void stop() {
        running = false;
        if (inputReader != null) inputReader.stop();
    }

    private void run() {
        long last = System.nanoTime();
        try {
            while (running) {
                long now = System.nanoTime();
                double dt = Math.min(0.1, (now - last) / 1e9);
                last = now;
                for (Runnable r; (r = inbox.poll()) != null; ) r.run();
                processInput();
                engine.update(dt);
                render();
                long spent = (System.nanoTime() - now) / 1_000_000;
                if (spent < tickMillis) Thread.sleep(tickMillis - spent);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (RuntimeException e) {
            log.error("Game loop berhenti karena error", e);
        } finally {
            running = false;
            renderer.close();
            ioWriter.shutdown();
            try { ioWriter.awaitTermination(1, TimeUnit.SECONDS); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
        }
    }

    private void processInput() {
        int budget = 32; // batasi per frame agar key-repeat tidak menumpuk
        Integer key;
        while (budget-- > 0 && running && (key = inputQueue.poll()) != null) {
            engine.handle(InputMapper.decode(key, engine.getState(), engine.isCoop()));
        }
    }

    private void render() {
        switch (engine.getState()) {
            case MENU -> {
                renderer.renderMenu(engine.getMenuIndex());
                renderer.renderError(engine.getError());
            }
            case HELP -> renderer.renderHowToPlay();
            case PLAYING -> renderer.renderGame(engine.snapshot());
            case PAUSED -> renderer.renderPause(engine.getPauseIndex());
            case WIN, LOSE -> renderer.renderGameOver(engine.snapshot());
            case EXIT -> { }
        }
    }

    /** Untuk tes dan GUI: memasukkan tombol seolah-olah ditekan pemain. */
    public void injectKey(int key) { inputQueue.offer(key); }

    public boolean isRunning() { return running; }

    public GameState state() { return engine.getState(); }
}
