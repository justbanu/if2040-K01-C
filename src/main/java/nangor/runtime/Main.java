package nangor.runtime;

import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import javax.swing.SwingUtilities;
import nangor.core.EventBus;
import nangor.core.GameConfig;
import nangor.core.GameEngine;
import nangor.core.GameEvent;
import nangor.core.Renderer;
import nangor.core.ScoreBoard;
import nangor.tools.MapMakerFrame;
import nangor.ui.RawTerminal;
import nangor.ui.TerminalRenderer;
import nangor.ui.swing.SwingRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Titik masuk. Opsi: --gui, --map FILE, --no-kick, --help. */
public final class Main {
    static {
        prepareLogging(); // harus sebelum logger pertama dibuat
    }

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private Main() { }

    /**
     * Log ke file (bukan ke layar) agar tidak merusak tampilan terminal. Bila folder logs tidak bisa dibuat,
     * log dialihkan ke file sementara.
     */
    static void prepareLogging() {
        if (System.getProperty("org.slf4j.simpleLogger.logFile") != null) return;
        try {
            java.nio.file.Files.createDirectories(Path.of("logs"));
        } catch (java.io.IOException e) {
            System.setProperty("org.slf4j.simpleLogger.logFile", java.nio.file.Path.of(System.getProperty("java.io.tmpdir"), "nangor-blast.log").toString());
        }
    }

    public static void main(String[] args) throws Exception {
        GameConfig config = GameConfig.load(Path.of("config", "settings.properties"));
        boolean gui = false;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--gui" -> gui = true;
                case "--no-kick" -> config.bombKick(false);
                case "--map" -> {
                    if (i + 1 >= args.length) { System.err.println("--map butuh path file"); return; }
                    config.mapPath(Path.of(args[++i]));
                }
                case "--help", "-h" -> { printHelp(); return; }
                default -> { System.err.println("Opsi tidak dikenal: " + args[i]); printHelp(); return; }
            }
        }
        if (gui && GraphicsEnvironment.isHeadless()) {
            System.err.println("Layar grafis tidak tersedia, memakai mode terminal.");
            gui = false;
        }

        Thread.currentThread().setName("main");
        EventBus<GameEvent> bus = new EventBus<>();
        GameEngine engine = new GameEngine(config, bus);
        ScoreBoard board = new ScoreBoard(config.highScorePath());

        Renderer renderer;
        KeySource keys = null;
        BlockingQueue<Integer> queue = new LinkedBlockingQueue<>();
        if (gui) {
            renderer = new SwingRenderer(queue, board);
        } else {
            RawTerminal terminal = new RawTerminal();
            Runtime.getRuntime().addShutdownHook(new Thread(terminal::restore, "terminal-restore"));
            renderer = new TerminalRenderer(terminal, board);
            keys = terminal;
        }

        GameLoop loop = new GameLoop(engine, renderer, keys, board, bus, queue, 33);
        loop.setMapMakerLauncher(() -> openMapMaker(engine, config));
        log.info("Nangor Blast dimulai (gui={}, map={})", gui, config.mapPath());
        loop.start();
        loop.await();
        log.info("Nangor Blast selesai");
        System.exit(0);
    }

    private static void openMapMaker(GameEngine engine, GameConfig config) {
        if (GraphicsEnvironment.isHeadless()) {
            engine.setError("Map Maker butuh layar grafis (tidak tersedia di lingkungan ini).");
            return;
        }
        SwingUtilities.invokeLater(() -> new MapMakerFrame(config.customMapPath()).setVisible(true));
        engine.setError("Map Maker dibuka di jendela terpisah. Simpan, lalu pilih 'Custom Map'.");
    }

    private static void printHelp() {
        System.out.println("""
                Nangor Blast
                  java -jar nangor-blast.jar [opsi]
                  --gui        tampilan Swing
                  --map FILE   pakai file map lain untuk 'Start Game'
                  --no-kick    matikan Bomb Kick
                  --help       bantuan ini""");
    }
}
