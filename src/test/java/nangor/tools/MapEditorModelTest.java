package nangor.tools;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MapEditorModelTest {
    static final List<String> GREEN_GARDEN = List.of(
            "##############", "#P..D...D...X#", "#.#.###.#.D..#", "#.#...#..E##.#", "#D..R...R....#",
            "###.###.###E.#", "#.E.D...#....#", "#.###.#...B..#", "#E....D.....E#", "##############");

    @TempDir Path dir;
    MapEditorModel m;

    @BeforeEach void setUp() { m = new MapEditorModel(); }

    @Test void templateIsValidAndHasRequiredSpawns() {
        assertTrue(m.validate().isEmpty(), () -> m.validate().toString());
        assertEquals(1, m.count('P'));
        assertEquals(5, m.count('E'));
        assertEquals(1, m.count('B'));
        assertEquals(1, m.count('X'));
    }

    @Test void shippedGreenGardenIsValidInEditor() throws IOException {
        m.load(GREEN_GARDEN);
        assertTrue(m.validate().isEmpty());
        assertEquals(GREEN_GARDEN, m.toLines());
        m.load(Path.of("config", "green_garden.map"));
        assertEquals(GREEN_GARDEN, m.toLines());
    }

    @Test void uniqueSymbolsMoveInsteadOfDuplicating() {
        m.paint(5, 5, 'P');
        assertEquals(1, m.count('P'));
        assertEquals('P', m.get(5, 5));
        assertEquals('.', m.get(1, 1));
        m.paint(6, 6, 'B');
        m.paint(7, 6, 'X');
        assertEquals(1, m.count('B') + m.count('X') - 1);
    }

    @Test void enemiesAreNotUnique() {
        m.paint(2, 2, 'E');
        assertEquals(6, m.count('E'));
        assertTrue(m.validate().get().contains("5"));
    }

    @Test void paintIgnoresOutOfGridAndRejectsUnknownBrush() {
        assertDoesNotThrow(() -> m.paint(-1, 3, '#'));
        assertDoesNotThrow(() -> m.paint(3, 99, '#'));
        assertThrows(IllegalArgumentException.class, () -> m.paint(2, 2, 'W'));
    }

    @Test void clearLeavesOnlyBorder() {
        m.clear();
        assertEquals(0, m.count('P') + m.count('E') + m.count('B') + m.count('X') + m.count('D'));
        assertTrue(m.validate().isPresent());
    }

    @Test void validatorProblemsAreReported() throws IOException {
        m.load(GREEN_GARDEN);
        m.paint(10, 7, '.');
        assertTrue(m.validate().get().contains("Boss") || m.validate().get().toLowerCase().contains("boss"));

        m.load(GREEN_GARDEN);
        m.paint(9, 3, '.');
        assertTrue(m.validate().isPresent(), "hanya 4 enemy");

        m.load(GREEN_GARDEN);
        m.paint(11, 1, '#');
        m.paint(12, 2, '#'); // pintu terkurung
        assertTrue(m.validate().isPresent());
    }

    @Test void loadRejectsBadDataAndKeepsGrid() throws IOException {
        m.load(GREEN_GARDEN);
        assertThrows(IOException.class, () -> m.load(List.of("#", "#")));
        List<String> badWidth = new ArrayList<>(GREEN_GARDEN);
        badWidth.set(3, "#.#...#..E##.");
        assertThrows(IOException.class, () -> m.load(badWidth));
        List<String> badSymbol = new ArrayList<>(GREEN_GARDEN);
        badSymbol.set(3, "#.#...#..E##W#");
        assertThrows(IOException.class, () -> m.load(badSymbol));
        assertEquals(GREEN_GARDEN, m.toLines());
    }

    @Test void saveRefusesInvalidMapAndRoundTripsValidOne() throws IOException {
        Path file = dir.resolve("nested").resolve("custom.map");
        MapEditorModel bad = new MapEditorModel();
        bad.paint(1, 1, '.');
        assertTrue(bad.save(file).isPresent());
        assertFalse(Files.exists(file));

        Optional<String> ok = m.save(file);
        assertTrue(ok.isEmpty());
        MapEditorModel again = new MapEditorModel();
        again.load(file);
        assertEquals(m.toLines(), again.toLines());
    }

    @Test void savedMapCanBePlayedByTheGame() throws IOException {
        Path file = dir.resolve("custom.map");
        assertTrue(m.save(file).isEmpty());
        nangor.core.GameEngine e = new nangor.core.GameEngine(nangor.core.GameConfig.defaults());
        assertTrue(e.startGame(false, file));
        assertEquals(nangor.core.GameState.PLAYING, e.getState());
        assertEquals(6, e.getEnemyManager().getEnemies().size());
    }
}
