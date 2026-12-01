package nangor.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ScoreTest {
    @Nested class Calculator {
        @Test void specValues() {
            assertEquals(100, ScoreCalculator.forNormalEnemy());
            assertEquals(500, ScoreCalculator.forBoss(false));
            assertEquals(250, ScoreCalculator.forBoss(true));
        }

        @ParameterizedTest
        @CsvSource({"3,120,1500", "0,0,0", "5,300,3500", "1,1,110"})
        void winBonus(int lives, int seconds, int expected) { assertEquals(expected, ScoreCalculator.winBonus(lives, seconds)); }

        @Test void negativeInputsRejected() {
            assertThrows(IllegalArgumentException.class, () -> ScoreCalculator.winBonus(-1, 10));
            assertThrows(IllegalArgumentException.class, () -> ScoreCalculator.timeBonus(-1));
            assertThrows(IllegalArgumentException.class, () -> ScoreCalculator.lifeBonus(-1));
        }
    }

    @Nested class HighScores {
        @TempDir Path dir;

        @Test void missingFileIsEmpty() { assertTrue(HighScoreStore.load(dir.resolve("none.txt")).isEmpty()); }

        @Test void keepsTopFiveSorted() {
            Path f = dir.resolve("sub").resolve("hs.txt"); // folder belum ada
            for (int s : new int[] {100, 900, 300, 700, 500, 200, 800}) HighScoreStore.add(f, s);
            assertEquals(List.of(900, 800, 700, 500, 300), HighScoreStore.load(f));
        }

        @Test void addReturnsRank() {
            Path f = dir.resolve("hs.txt");
            assertEquals(1, HighScoreStore.add(f, 500));
            assertEquals(1, HighScoreStore.add(f, 900));
            assertEquals(2, HighScoreStore.add(f, 600));
            assertEquals(0, HighScoreStore.add(f, 0), "skor 0 tidak masuk papan");
        }

        @Test void qualifies() {
            Path f = dir.resolve("hs.txt");
            assertFalse(HighScoreStore.qualifies(f, 0));
            for (int s : new int[] {100, 200, 300, 400, 500}) HighScoreStore.add(f, s);
            assertFalse(HighScoreStore.qualifies(f, 100));
            assertTrue(HighScoreStore.qualifies(f, 101));
        }

        @Test void corruptLinesAreSkippedAndLoadSorts() throws IOException {
            Path f = dir.resolve("hs.txt");
            Files.write(f, List.of("abc", "10", "", "x9", "30", "20"));
            assertEquals(List.of(30, 20, 10), HighScoreStore.load(f));
        }

        @Test void noTemporaryFileLeftBehind() throws IOException {
            Path f = dir.resolve("hs.txt");
            HighScoreStore.add(f, 50);
            try (var files = Files.list(dir)) { assertTrue(files.noneMatch(p -> p.toString().endsWith(".tmp"))); }
        }

        @Test void scoreBoardRefreshesAfterRecord() {
            ScoreBoard board = new ScoreBoard(dir.resolve("hs.txt"));
            assertTrue(board.top().isEmpty());
            assertEquals(1, board.record(777));
            assertEquals(List.of(777), board.top());
        }

        @Test void safeUnderConcurrentWrites() throws Exception {
            Path f = dir.resolve("hs.txt");
            var pool = java.util.concurrent.Executors.newFixedThreadPool(4);
            var tasks = new java.util.ArrayList<java.util.concurrent.Future<?>>();
            for (int i = 1; i <= 40; i++) { int s = i * 10; tasks.add(pool.submit(() -> HighScoreStore.add(f, s))); }
            for (var t : tasks) t.get();
            pool.shutdown();
            assertEquals(List.of(400, 390, 380, 370, 360), HighScoreStore.load(f));
        }
    }
}
