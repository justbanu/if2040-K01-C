package nangor.terminal;

import nangor.audio.SoundPlayer;
import nangor.core.GameEngine;
import nangor.core.GameState;
import nangor.core.map.MapValidationException;
import nangor.runtime.CommandQueue;
import nangor.runtime.KeyBindings;
import nangor.runtime.LoopGroup;
import nangor.runtime.MapRotation;
import nangor.runtime.Renderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Game process mode terminal: input-reader mengisi antrean, thread pemanggil (player-action) mengeksekusinya,
 * sementara bomb-map-loop, enemy-loop, dan renderer berjalan paralel.
 */
public final class TerminalGame {
    private static final Logger LOG = LoggerFactory.getLogger(TerminalGame.class);
    private static final long RENDER_PERIOD_MILLIS = 40;
    private static final long INPUT_WAIT_MILLIS = 20;
    private static final int END_OF_INPUT = -1;
    private static final int CTRL_C = 3;

    private final GameEngine engine;
    private final CommandQueue<Integer> input;
    private final Renderer renderer;

    private final MapRotation maps;
    private final SoundPlayer sound;

    public TerminalGame(GameEngine engine, CommandQueue<Integer> input, Renderer renderer,
                        MapRotation maps, SoundPlayer sound) {
        this.maps = maps;
        this.sound = sound;
        this.engine = engine;
        this.input = input;
        this.renderer = renderer;
    }

    public void run() throws InterruptedException {
        try (LoopGroup loops = LoopGroup.simulation(engine)) {
            loops.start("renderer", RENDER_PERIOD_MILLIS, () -> renderer.render(engine.snapshot()));
            while (engine.state() != GameState.EXIT) {
                if (loops.failure().isPresent()) {
                    throw loops.failure().get();
                }
                Integer key = input.poll(INPUT_WAIT_MILLIS);
                if (key != null) {
                    handle(key);
                }
            }
        }
        renderer.render(engine.snapshot());
    }

    /** Memproses satu tombol. Tombol antrean dibuang bila layar berganti agar tidak terbawa. */
    void handle(int key) {
        GameState before = engine.state();
        if (before == GameState.MENU && (key == 'c' || key == 'C')) {
            engine.configure(!engine.cooperative(), engine.kickEnabled());
        } else if (before == GameState.MENU && (key == 'k' || key == 'K')) {
            engine.configure(engine.cooperative(), !engine.kickEnabled());
        } else if (before == GameState.MENU && (key == 'g' || key == 'G')) {
            nextMap();
        } else if (before == GameState.MENU && (key == 's' || key == 'S')) {
            sound.toggle();
        } else {
            engine.accept(KeyBindings.decode(key, before, engine.cooperative()));
        }
        if (engine.state() != before) {
            input.discardUnless(pending -> pending == END_OF_INPUT || pending == CTRL_C);
        }
    }

    private void nextMap() {
        try {
            engine.useMap(maps.next().map());
        } catch (MapValidationException e) {
            LOG.warn("Map acak gagal dibuat; map sebelumnya tetap dipakai", e);
        }
    }
}
