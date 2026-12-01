package nangor.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class GameSnapshotTest {
    private static GameSnapshot make(char[][] terrain) {
        return new GameSnapshot(terrain, List.of(), List.of(), null, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                GameState.PLAYING, "Green Garden", 120, 250, 0, false, null, 0, 0, 0, List.of(), 0);
    }

    @Test void copiesTerrainOnConstructionAndAccess() {
        char[][] src = {{'#', '.'}, {'.', 'X'}};
        GameSnapshot s = make(src);
        src[0][0] = 'D';
        assertEquals('#', s.terrainAt(0, 0));
        s.terrain()[0][0] = 'Z';
        assertEquals('#', s.terrainAt(0, 0));
    }

    @Test void terrainAtOutsideGridIsSpace() {
        GameSnapshot s = make(new char[][] {{'#'}});
        assertEquals(' ', s.terrainAt(-1, 0));
        assertEquals(' ', s.terrainAt(0, 3));
        assertEquals(1, s.rows());
        assertEquals(1, s.cols());
    }

    @Test void equalityIsStructural() {
        assertEquals(make(new char[][] {{'#', '.'}}), make(new char[][] {{'#', '.'}}));
        assertEquals(make(new char[][] {{'#', '.'}}).hashCode(), make(new char[][] {{'#', '.'}}).hashCode());
        assertNotEquals(make(new char[][] {{'#', '.'}}), make(new char[][] {{'#', 'D'}}));
    }

    @Test void nullTerrainRejectedAndNullStationBecomesEmpty() {
        assertThrows(NullPointerException.class, () -> make(null));
        GameSnapshot s = new GameSnapshot(new char[][] {{'.'}}, List.of(), List.of(), null, List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), GameState.PLAYING, null, 0, 0, 0, false, null, 0, 0, 0, List.of(), 0);
        assertEquals("", s.stationName());
    }

    @Test void listsAreImmutable() {
        GameSnapshot s = make(new char[][] {{'.'}});
        assertThrows(UnsupportedOperationException.class, () -> s.players().add(null));
        assertThrows(UnsupportedOperationException.class, () -> s.effects().add(null));
    }
}
