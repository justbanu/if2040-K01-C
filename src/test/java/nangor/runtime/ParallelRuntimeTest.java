package nangor.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;
import nangor.core.GameCommand;
import nangor.core.GameEngine;
import nangor.core.GameState;
import nangor.core.event.GameEvent;
import nangor.core.map.MapLoader;
import nangor.core.map.MapValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ParallelRuntimeTest {
    private static GameEngine engine() throws MapValidationException {
        return new GameEngine(MapLoader.load(Path.of("config")), new Random(17), System::nanoTime);
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + 3_000_000_000L;
        while (!condition.getAsBoolean()) {
            assertTrue(System.nanoTime() < deadline, "waktu tunggu habis");
            Thread.sleep(5);
        }
    }

    @Test
    void loopsAdvanceTimeAndPauseFreezesEverything() throws Exception {
        GameEngine engine = engine();
        engine.accept(GameCommand.Action.START);
        try (LoopGroup loops = LoopGroup.simulation(engine)) {
            await(() -> engine.snapshot().elapsedMillis() >= 200);
            engine.accept(GameCommand.Action.PAUSE);
            var frozen = engine.snapshot();
            Thread.sleep(150);
            assertEquals(frozen, engine.snapshot());
            engine.accept(GameCommand.Action.PAUSE);
            await(() -> engine.snapshot().elapsedMillis() > frozen.elapsedMillis());
            assertTrue(loops.failure().isEmpty());
        }
    }

    @Test
    void commandsAreSafeWhileLoopsRun() throws Exception {
        GameEngine engine = engine();
        engine.configure(true, true);
        engine.accept(GameCommand.Action.START);
        try (LoopGroup loops = LoopGroup.simulation(engine)) {
            for (int i = 0; i < 2000; i++) {
                engine.accept(KeyBindings.decode("wasdb "
                        .charAt(i % 6), GameState.PLAYING));
                engine.snapshot();
            }
            assertTrue(loops.failure().isEmpty());
        }
    }

    @Test
    void finishedGameIsSavedToHighScore(@TempDir Path directory) {
        Path file = directory.resolve("scores.txt");
        try (HighScoreRecorder recorder = new HighScoreRecorder(file)) {
            recorder.accept(new GameEvent.GameEnded(GameState.WIN, 1200, false));
        }
        try (HighScoreRecorder reloaded = new HighScoreRecorder(file)) {
            assertEquals(List.of(1200), reloaded.top());
        }
    }
}
