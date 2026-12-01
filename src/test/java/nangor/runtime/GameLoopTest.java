package nangor.runtime;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import nangor.core.EventBus;
import nangor.core.GameConfig;
import nangor.core.GameEngine;
import nangor.core.GameEvent;
import nangor.core.GameSnapshot;
import nangor.core.GameState;
import nangor.core.Renderer;
import nangor.core.ScoreBoard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tes integrasi: tombol -> antrean -> command -> engine -> renderer, dengan thread sungguhan. */
class GameLoopTest {
    @TempDir Path dir;

    static final class FakeRenderer implements Renderer {
        final List<String> calls = Collections.synchronizedList(new ArrayList<>());
        final AtomicBoolean closed = new AtomicBoolean();
        volatile GameSnapshot last;
        @Override public void renderMenu(int s) { calls.add("menu"); }
        @Override public void renderHowToPlay() { calls.add("help"); }
        @Override public void renderGame(GameSnapshot s) { calls.add("game"); last = s; }
        @Override public void renderGameOver(GameSnapshot s) { calls.add("over"); last = s; }
        @Override public void renderPause(int s) { calls.add("pause"); }
        @Override public void renderError(String m) { if (m != null) calls.add("error:" + m); }
        @Override public void close() { closed.set(true); }
    }

    private static final KeySource IDLE = () -> {
        try { Thread.sleep(15); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        return KeySource.NONE;
    };

    private static void waitFor(BooleanSupplier c) throws InterruptedException {
        for (int i = 0; i < 150 && !c.getAsBoolean(); i++) Thread.sleep(20);
        assertTrue(c.getAsBoolean(), "kondisi tidak tercapai tepat waktu");
    }

    private GameLoop make(GameEngine e, FakeRenderer r, EventBus<GameEvent> bus) {
        return new GameLoop(e, r, IDLE, new ScoreBoard(dir.resolve("hs.txt")), bus, 10);
    }

    @Test void fullFlowMenuPlayPauseMenuExit() throws Exception {
        EventBus<GameEvent> bus = new EventBus<>();
        GameEngine engine = new GameEngine(GameConfig.defaults(), bus);
        FakeRenderer r = new FakeRenderer();
        GameLoop loop = make(engine, r, bus);
        loop.start();
        waitFor(() -> r.calls.contains("menu"));

        loop.injectKey('z');                                   // input salah di menu
        waitFor(() -> r.calls.stream().anyMatch(c -> c.startsWith("error:")));
        loop.injectKey('1');                                   // Start Game
        waitFor(() -> engine.getState() == GameState.PLAYING);
        waitFor(() -> r.calls.contains("game"));
        loop.injectKey('d');
        loop.injectKey('p');
        waitFor(() -> engine.getState() == GameState.PAUSED);
        waitFor(() -> r.calls.contains("pause"));
        loop.injectKey('m');                                   // kembali ke menu
        waitFor(() -> engine.getState() == GameState.MENU);
        loop.injectKey('6');                                   // Exit
        loop.await();
        assertTrue(r.closed.get());
        assertEquals(GameState.EXIT, engine.getState());
    }

    @Test void helpScreenReturnsOnAnyKey() throws Exception {
        EventBus<GameEvent> bus = new EventBus<>();
        GameEngine engine = new GameEngine(GameConfig.defaults(), bus);
        FakeRenderer r = new FakeRenderer();
        GameLoop loop = make(engine, r, bus);
        loop.start();
        loop.injectKey('5');
        waitFor(() -> r.calls.contains("help"));
        loop.injectKey('x');
        waitFor(() -> engine.getState() == GameState.MENU);
        loop.stop();
        loop.await();
    }

    @Test void menuNavigationWithEnterStartsCoop() throws Exception {
        EventBus<GameEvent> bus = new EventBus<>();
        GameEngine engine = new GameEngine(GameConfig.defaults(), bus);
        FakeRenderer r = new FakeRenderer();
        GameLoop loop = make(engine, r, bus);
        loop.start();
        loop.injectKey('s');
        loop.injectKey('\n'); // opsi kedua = co-op
        waitFor(() -> engine.getState() == GameState.PLAYING);
        waitFor(() -> r.last != null && r.last.players().size() == 2);
        loop.stop();
        loop.await();
    }

    @Test void gameOverSavesHighScoreOnWriterThread() throws Exception {
        EventBus<GameEvent> bus = new EventBus<>();
        GameEngine engine = new GameEngine(GameConfig.defaults().timerSeconds(0.3).seed(3), bus);
        FakeRenderer r = new FakeRenderer();
        ScoreBoard board = new ScoreBoard(dir.resolve("hs.txt"));
        GameLoop loop = new GameLoop(engine, r, IDLE, board, bus, 10);
        loop.start();
        loop.injectKey('1');
        waitFor(() -> engine.getState() == GameState.LOSE);
        waitFor(() -> r.calls.contains("over"));
        // skor LOSE = 0 -> tidak masuk papan, tapi loop tetap sehat dan menampilkan Game Over
        loop.injectKey('m');
        waitFor(() -> engine.getState() == GameState.MENU);
        loop.stop();
        loop.await();
        assertTrue(board.top().isEmpty());
    }

    @Test void winningRecordsScoreAndShowsRank() throws Exception {
        EventBus<GameEvent> bus = new EventBus<>();
        GameEngine engine = new GameEngine(GameConfig.defaults().seed(3), bus);
        FakeRenderer r = new FakeRenderer();
        ScoreBoard board = new ScoreBoard(dir.resolve("hs.txt"));
        GameLoop loop = new GameLoop(engine, r, IDLE, board, bus, 10);
        // memenangkan permainan lewat engine, di dalam thread test (loop belum jalan = tidak ada race)
        engine.menuSelect(nangor.core.MenuOption.START);
        engine.getEnemyManager().getEnemies().forEach(e -> e.takeDamage(99));
        engine.teleport(0, engine.getMap().getExit());
        loop.start();
        waitFor(() -> engine.getState() == GameState.WIN);
        waitFor(() -> r.calls.contains("over"));
        waitFor(() -> !board.top().isEmpty());
        waitFor(() -> r.last != null && r.last.highScoreRank() == 1);
        assertEquals(engine.score(), board.top().get(0));
        loop.stop();
        loop.await();
    }

    @Test void eofStopsLoopAndClosesRenderer() throws Exception {
        EventBus<GameEvent> bus = new EventBus<>();
        FakeRenderer r = new FakeRenderer();
        GameLoop loop = make(new GameEngine(GameConfig.defaults(), bus), r, bus);
        loop.start();
        loop.injectKey(KeyBindings.EOF);
        loop.await();
        assertTrue(r.closed.get());
        assertFalse(loop.isRunning());
    }

    @Test void mapMakerRequestReachesLauncher() throws Exception {
        EventBus<GameEvent> bus = new EventBus<>();
        GameEngine engine = new GameEngine(GameConfig.defaults(), bus);
        FakeRenderer r = new FakeRenderer();
        GameLoop loop = make(engine, r, bus);
        AtomicBoolean launched = new AtomicBoolean();
        loop.setMapMakerLauncher(() -> launched.set(true));
        loop.start();
        loop.injectKey('4');
        waitFor(launched::get);
        loop.stop();
        loop.await();
    }
}
