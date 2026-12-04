package nangor.core.map;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;

/** F00.3 dan F07. */
class MapLoaderTest {
    private static List<String> rows() throws IOException {
        return new ArrayList<>(Files.readAllLines(Path.of("config/green-garden.map")));
    }

    private static Properties settings() throws IOException {
        Properties p = new Properties();
        try (var in = Files.newInputStream(Path.of("config/green-garden.properties"))) {
            p.load(in);
        }
        return p;
    }

    private static void rejects(List<String> rows, Properties settings) {
        MapValidationException e = assertThrows(MapValidationException.class, () -> MapLoader.parse(rows, settings));
        assertFalse(e.getMessage().isBlank());
    }

    @Test
    void shippedLayoutMatchesSpecification() throws Exception {
        assertEquals(List.of("##############", "#P..D...D...X#", "#.#.###.#.D..#", "#.#...#..E##.#",
                "#D..R...R....#", "###.###.###E.#", "#.E.D...#....#", "#.###.#...B..#", "#E....D.....E#",
                "##############"), MapLoader.load(Path.of("config")).rows());
        assertEquals(MapLoader.load(Path.of("config")).rows(), MapLoader.load(null).rows(), "bawaan JAR");
    }

    @Test
    void rejectsWrongSizeSymbolSpawnAndBorder() throws Exception {
        rejects(rows().subList(0, 9), settings());
        for (String[] change : new String[][] {{"P", "."}, {"X", "G"}}) {
            List<String> wrong = rows();
            wrong.set(1, wrong.get(1).replace(change[0], change[1]));
            rejects(wrong, settings());
        }
        List<String> open = rows();
        open.set(0, ".#############");
        rejects(open, settings());
    }

    @Test
    void rejectsUnreachablePlayer() throws Exception {
        List<String> walled = rows();
        walled.set(1, "#P#.D...D...X#");
        walled.set(2, "###.###.#.D..#");
        rejects(walled, settings());
    }

    @Test
    void rejectsArenaContainingOnlyTheBoss() throws Exception {
        Properties p = settings();
        p.setProperty("arena", "10,7,10,7");
        rejects(rows(), p);
    }

    @Test
    void rejectsArenaThatCanOnlyBeEnteredThroughTheBoss() throws Exception {
        Properties p = settings();
        p.setProperty("arena", "10,6,10,7");
        List<String> walled = rows();
        walled.set(6, "#.E.D...##.#.#");
        rejects(walled, p);
    }

    @Test
    void acceptsArenaAccessibleAfterBreakingABlock() throws Exception {
        Properties p = settings();
        p.setProperty("arena", "10,7,11,7");
        List<String> blocked = rows();
        blocked.set(7, "#.###.#...BR.#");
        assertEquals(new Arena(10, 7, 11, 7), MapLoader.parse(blocked, p).arena());
    }

    @Test
    void rejectsBadSettings() throws Exception {
        for (String[] change : new String[][] {{"remote", "0,0"}, {"enemy.0", "PATROL;9,3;7,3"},
                {"arena", "0,0,3,3"}, {"enemy.0", "ALIEN;9,3;8,3"}}) {
            Properties p = settings();
            p.setProperty(change[0], change[1]);
            rejects(rows(), p);
        }
        Properties missing = settings();
        missing.remove("remote");
        rejects(rows(), missing);
    }

    @Test
    void missingFileKeepsCause() {
        MapValidationException e = assertThrows(MapValidationException.class,
                () -> MapLoader.load(Path.of("tidak-ada")));
        assertNotNull(e.getCause());
    }

    @Test
    void customMapRoundTrips() throws Exception {
        List<String> editable = MapLoader.load(Path.of("config")).editableRows();
        assertEquals(editable, MapLoader.custom(editable).editableRows());
        List<String> noRemote = editable.stream().map(row -> row.replace('r', '.')).toList();
        assertThrows(MapValidationException.class, () -> MapLoader.custom(noRemote));
    }
}
