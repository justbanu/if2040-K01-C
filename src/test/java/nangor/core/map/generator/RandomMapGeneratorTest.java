package nangor.core.map.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import nangor.core.GameCommand;
import nangor.core.GameEngine;
import nangor.core.GameState;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.core.map.Position;
import org.junit.jupiter.api.Test;

class RandomMapGeneratorTest {
    @Test
    void sameSeedGivesSameMapAndDifferentSeedDoesNot() throws Exception {
        for (Difficulty difficulty : Difficulty.values()) {
            assertEquals(RandomMapGenerator.generate(77, difficulty).editableRows(),
                    RandomMapGenerator.generate(77, difficulty).editableRows());
        }
        assertNotEquals(RandomMapGenerator.generate(1, Difficulty.NORMAL).editableRows(),
                RandomMapGenerator.generate(2, Difficulty.NORMAL).editableRows());
    }

    @Test
    void manySeedsProducePlayableMapsInBothModes() throws Exception {
        for (Difficulty difficulty : Difficulty.values()) {
            for (long seed = 0; seed < 200; seed++) {
                MapDefinition map = RandomMapGenerator.generate(seed, difficulty);
                assertEquals(5, map.enemies().size());
                for (Position safe : new Position[] {new Position(3, 1), new Position(1, 2), new Position(1, 3)}) {
                    assertEquals('.', map.rows().get(safe.y()).charAt(safe.x()), "zona aman seed " + seed);
                }
                assertTrue(map.enemies().stream()
                        .allMatch(e -> e.spawn().distance(map.playerSpawn()) >= difficulty.minEnemyDistance));
                // Round trip lewat format Map Maker.
                assertEquals(map.editableRows(), MapLoader.custom(map.editableRows()).editableRows());
                GameEngine engine = new GameEngine(map, new Random(seed), () -> 0);
                engine.configure(true, true);
                engine.accept(GameCommand.Action.START);
                assertEquals(GameState.PLAYING, engine.state());
            }
        }
    }

    @Test
    void difficultyNames() {
        assertEquals(Difficulty.HARD, Difficulty.parse("SULIT"));
        assertThrows(IllegalArgumentException.class, () -> Difficulty.parse("gila"));
    }
}
