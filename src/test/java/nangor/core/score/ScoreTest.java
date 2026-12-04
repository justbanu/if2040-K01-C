package nangor.core.score;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScoreTest {
    @Test
    void winBonus() {
        assertEquals(3 * 100 + 200 * 10, ScoreCalculator.winBonus(3, 200));
        assertThrows(IllegalArgumentException.class, () -> ScoreCalculator.winBonus(-1, 0));
    }

    @Test
    void keepsTopFiveAndSkipsCorruptLines(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("scores.txt");
        Files.writeString(file, "10\nrusak\n");
        ScoreBoard board = new ScoreBoard(file);
        assertEquals(List.of(10), board.top());
        for (int score : new int[] {50, 20, 40, 30, 60}) {
            board.record(score);
        }
        assertEquals(List.of(60, 50, 40, 30, 20), board.top());
        assertEquals(0, board.record(0));
        assertEquals(0, board.record(1));
        assertEquals(1, board.record(99));
    }
}
