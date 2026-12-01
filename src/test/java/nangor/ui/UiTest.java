package nangor.ui;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import nangor.core.GameConfig;
import nangor.core.GameEngine;
import nangor.core.GameSnapshot;
import nangor.core.GameState;
import nangor.core.MenuOption;
import nangor.core.ScoreBoard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UiTest {
    @TempDir Path dir;
    GameEngine engine;

    @BeforeEach void setUp() {
        engine = new GameEngine(GameConfig.defaults().seed(5));
        engine.menuSelect(MenuOption.START);
    }

    static final class Capture implements TerminalOutput {
        final List<String> writes = new ArrayList<>();
        @Override public void write(String text) { writes.add(text); }
        String all() { return String.join("", writes); }
        String last() { return writes.isEmpty() ? "" : writes.get(writes.size() - 1); }
    }

    private static String plain(String s) { return s.replaceAll("\u001b\\[[0-9;?]*[A-Za-z]", ""); }

    @Test void timeFormatAndBar() {
        assertEquals("05:00", Hud.formatTime(300));
        assertEquals("00:07", Hud.formatTime(7));
        assertEquals("########", Hud.bar(8, 8, 8));
        assertEquals("----", Hud.bar(0, 8, 4));
        assertEquals("####", Hud.bar(99, 8, 4));
        assertEquals("--", Hud.bar(1, 0, 2));
    }

    @Test void hudShowsCoreInformation() {
        String all = String.join("\n", Hud.lines(engine.snapshot()));
        assertTrue(all.contains("SCORE 000000"));
        assertTrue(all.contains("05:00"));
        assertTrue(all.contains("NYAWA ***"));
        assertTrue(all.contains("NORMAL"));
        assertTrue(all.contains("DRACO"));
        assertTrue(all.contains("8/8"));
    }

    @Test void hudShowsBothPlayersInCoop() {
        engine.menuSelect(MenuOption.START); // sudah PLAYING, abaikan
        GameEngine coop = new GameEngine(GameConfig.defaults());
        coop.menuSelect(MenuOption.COOP);
        String all = String.join("\n", Hud.lines(coop.snapshot()));
        assertTrue(all.contains("P1 ") && all.contains("P2 "));
    }

    @Test void gameOverScreenShowsBreakdownAndRank() {
        engine.getEnemyManager().getEnemies().forEach(e -> e.takeDamage(99));
        engine.teleport(0, engine.getMap().getExit());
        engine.update(0.05);
        engine.setHighScores(List.of(1500, 900), 1);
        String text = String.join("\n", Hud.gameOverLines(engine.snapshot()));
        assertTrue(text.contains("MISI SELESAI"));
        assertTrue(text.contains("SKOR AKHIR"));
        assertTrue(text.contains("Peringkat #1"));
        assertTrue(text.contains("001500"));
    }

    @Test void howToPlayMentionsBothPlayersAndBonuses() {
        String text = String.join("\n", Hud.howToPlayLines());
        assertTrue(text.contains("PLAYER 1") && text.contains("PLAYER 2"));
        assertTrue(text.contains("menendang"));
    }

    @Test void colorizeAlwaysEndsWithReset() {
        for (char c : "#DRP2EBX*^!oO@+fsrh. ".toCharArray()) assertTrue(TerminalRenderer.colorize(c).endsWith("\033[0m"));
    }

    @Test void gameFrameContainsGridHeaderAndHud() {
        Capture out = new Capture();
        new TerminalRenderer(out, new ScoreBoard(dir.resolve("hs.txt"))).renderGame(engine.snapshot());
        String frame = plain(out.last());
        assertTrue(frame.contains("Green Garden"));
        assertTrue(frame.contains("P "), "pemain digambar");
        assertTrue(frame.contains("B "), "boss digambar");
        assertTrue(frame.contains("NYAWA"));
        assertTrue(out.last().startsWith("\033[2J\033[H"), "frame pertama membersihkan layar");
    }

    @Test void secondFrameOfSameScreenDoesNotClearScreen() {
        Capture out = new Capture();
        TerminalRenderer r = new TerminalRenderer(out, new ScoreBoard(dir.resolve("hs.txt")));
        r.renderGame(engine.snapshot());
        r.renderGame(engine.snapshot());
        assertFalse(out.last().contains("\033[2J"));
    }

    @Test void menuListsAllOptionsAndHighlightsSelection() {
        Capture out = new Capture();
        ScoreBoard board = new ScoreBoard(dir.resolve("hs.txt"));
        board.record(1234);
        new TerminalRenderer(out, board).renderMenu(2);
        String text = plain(out.last());
        for (MenuOption o : MenuOption.values()) assertTrue(text.contains(o.label()), o.label());
        assertTrue(text.contains("> 3. Custom Map"));
        assertTrue(text.contains("001234"));
    }

    @Test void errorLineIsWrittenOnlyWhenPresent() {
        Capture out = new Capture();
        TerminalRenderer r = new TerminalRenderer(out, new ScoreBoard(dir.resolve("hs.txt")));
        r.renderError(null);
        assertTrue(out.writes.isEmpty());
        r.renderError("map rusak");
        assertTrue(plain(out.last()).contains("map rusak"));
    }

    @Test void pauseAndGameOverFramesRender() {
        Capture out = new Capture();
        TerminalRenderer r = new TerminalRenderer(out, new ScoreBoard(dir.resolve("hs.txt")));
        r.renderPause(1);
        assertTrue(plain(out.last()).contains("> Restart"));
        GameSnapshot s = engine.snapshot();
        assertEquals(GameState.PLAYING, s.state());
        r.renderHowToPlay();
        assertTrue(plain(out.last()).contains("HOW TO PLAY"));
    }
}
