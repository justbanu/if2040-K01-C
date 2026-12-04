package nangor;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.Random;
import nangor.audio.SoundPlayer;
import nangor.core.GameEngine;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.core.map.MapValidationException;
import nangor.core.map.generator.Difficulty;
import nangor.gui.GameAssets;
import nangor.gui.GameWindow;
import nangor.gui.MapDraft;
import nangor.runtime.CommandQueue;
import nangor.runtime.HighScoreRecorder;
import nangor.runtime.KeyboardReader;
import nangor.runtime.MapRotation;
import nangor.terminal.ConsoleTerminal;
import nangor.terminal.TerminalGame;
import nangor.terminal.TerminalRenderer;

public final class Main {
    private static final String USAGE = "java -jar target/nangor-blast.jar [--gui | --plain] [--coop | --pvp] "
            + "[--map FILE | --random mudah|normal|sulit] [--mute] [--config DIR] [--scores FILE] [--seed NUMBER]";

    private Main() { }

    private static final class Options {
        boolean plain;
        boolean gui;
        boolean coop;
        boolean pvp;
        boolean sound = true;
        Difficulty random;
        Path config;
        Path map;
        Path scores = Path.of("config", "highscores.txt");
        long seed = System.nanoTime();
    }

    public static void main(String[] args) {
        try {
            run(args);
        } catch (IOException | MapValidationException | IllegalArgumentException e) {
            System.err.println("Nangor Blast: " + e.getMessage());
            System.exit(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void run(String[] args) throws IOException, MapValidationException, InterruptedException {
        for (String arg : args) {
            if (arg.equals("--help")) {
                System.out.println(USAGE);
                return;
            }
        }
        Options options = parse(args);
        MapDefinition original = MapLoader.load(options.config);
        MapRotation.Choice chosen;
        if (options.map != null) {
            chosen = new MapRotation.Choice("kreasi pemain", MapDraft.load(options.map).validate());
        } else if (options.random != null) {
            chosen = MapRotation.random(options.seed, options.random);
        } else {
            chosen = new MapRotation.Choice(MapRotation.ORIGINAL_NAME, original);
        }
        if (options.gui) {
            gui(original, chosen, options);
        } else {
            terminal(new MapRotation(original, chosen, options.seed), options);
        }
    }

    private static Options parse(String[] args) {
        Options options = new Options();
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--plain" -> options.plain = true;
                case "--gui" -> options.gui = true;
                case "--coop" -> options.coop = true;
                case "--pvp" -> options.pvp = true;
                case "--mute" -> options.sound = false;
                case "--random" -> options.random = Difficulty.parse(value(args, ++i));
                case "--map" -> options.map = Path.of(value(args, ++i));
                case "--config" -> options.config = Path.of(value(args, ++i));
                case "--scores" -> options.scores = Path.of(value(args, ++i));
                case "--seed" -> options.seed = Long.parseLong(value(args, ++i));
                default -> throw new IllegalArgumentException("Opsi tidak dikenal: " + args[i]);
            }
        }
        if (options.gui && options.plain) {
            throw new IllegalArgumentException("--gui tidak dapat digabung dengan --plain");
        }
        if (options.coop && options.pvp) {
            throw new IllegalArgumentException("--coop tidak dapat digabung dengan --pvp");
        }
        if (options.map != null && options.random != null) {
            throw new IllegalArgumentException("--map tidak dapat digabung dengan --random");
        }
        return options;
    }

    private static String value(String[] args, int index) {
        if (index >= args.length) {
            throw new IllegalArgumentException(args[index - 1] + " memerlukan nilai");
        }
        return args[index];
    }

    private static void gui(MapDefinition original, MapRotation.Choice chosen, Options options)
            throws IOException {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            throw new IllegalArgumentException("GUI memerlukan desktop grafis");
        }
        GameAssets.preload();
        javax.swing.SwingUtilities.invokeLater(() -> {
            GameWindow window = new GameWindow(original, options.seed, options.scores, SoundPlayer.system(options.sound));
            if (chosen.map() != original) {
                window.useMap(chosen.name(), chosen.map());
            }
            window.setModes(options.coop, options.pvp);
            window.setVisible(true);
        });
    }

    private static void terminal(MapRotation maps, Options options) throws IOException, InterruptedException {
        Thread.currentThread().setName("player-action");
        GameEngine engine = new GameEngine(maps.current().map(), new Random(options.seed), System::nanoTime);
        engine.configure(options.coop);
        engine.configurePvp(options.pvp);
        CommandQueue<Integer> queue = new CommandQueue<>(256);
        try (HighScoreRecorder scores = new HighScoreRecorder(options.scores);
             SoundPlayer sound = SoundPlayer.system(options.sound);
             ConsoleTerminal console = options.plain ? null : ConsoleTerminal.open(() -> interrupt(queue))) {
            engine.events().subscribe(scores);
            engine.events().subscribe(sound);
            Reader input = console == null ? new InputStreamReader(System.in, Charset.defaultCharset()) : console.reader();
            PrintWriter output = console == null ? new PrintWriter(System.out, false, Charset.defaultCharset())
                    : console.writer();
            TerminalRenderer renderer = new TerminalRenderer(output, console != null,
                    () -> new TerminalRenderer.MenuInfo(engine.cooperative(), scores.top(),
                            maps.current().name(), sound.enabled(), engine.pvp()));
            Thread keyboard = new Thread(new KeyboardReader(input, queue), "input-reader");
            keyboard.setDaemon(true);
            keyboard.start();
            try {
                new TerminalGame(engine, queue, renderer, maps, sound).run();
            } finally {
                keyboard.interrupt();
            }
        }
    }

    private static void interrupt(CommandQueue<Integer> queue) {
        try {
            queue.put(3);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
