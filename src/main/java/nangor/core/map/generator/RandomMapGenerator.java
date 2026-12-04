package nangor.core.map.generator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import nangor.core.map.Direction;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.core.map.MapValidationException;
import nangor.core.map.Position;

/**
 * Membangun grid acak bergaya Bomberman, lalu memvalidasinya dengan {@link MapLoader#custom} yang sama
 * dengan Map Maker. Percobaan yang tidak valid diulang. Seed dan kesulitan yang sama menghasilkan map
 * yang sama.
 */
public final class RandomMapGenerator {
    private static final int MAX_ATTEMPTS = 50;
    private static final int ENEMIES = 5;
    private static final int MIN_DESTRUCTIBLE = 8;
    private static final int MIN_REINFORCED = 1;
    private static final int W = MapDefinition.WIDTH;
    private static final int H = MapDefinition.HEIGHT;

    private static final Position PLAYER = new Position(1, 1);
    private static final Position REMOTE = new Position(2, 1);
    private static final Position EXIT = new Position(W - 2, 1);
    private static final Position BOSS = new Position(W - 4, H - 3);

    private RandomMapGenerator() { }

    public static MapDefinition generate(long seed, Difficulty difficulty) throws MapValidationException {
        MapValidationException last = null;
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            Random random = new Random(seed * 31 + attempt);
            try {
                return MapLoader.custom(rows(random, difficulty));
            } catch (MapValidationException e) {
                last = e;
            }
        }
        throw new MapValidationException("Gagal membuat map acak yang valid", last);
    }

    private static List<String> rows(Random random, Difficulty difficulty) {
        char[][] grid = new char[H][W];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                boolean border = x == 0 || y == 0 || x == W - 1 || y == H - 1;
                grid[y][x] = border || x % 2 == 0 && y % 2 == 0 ? '#' : '.';
            }
        }
        set(grid, PLAYER, 'P');
        set(grid, REMOTE, 'r');
        set(grid, EXIT, 'X');
        set(grid, BOSS, 'B');
        scatterBlocks(grid, random, difficulty);
        placeEnemies(grid, random, difficulty);
        List<String> rows = new ArrayList<>();
        for (char[] row : grid) {
            rows.add(new String(row));
        }
        return rows;
    }

    private static void scatterBlocks(char[][] grid, Random random, Difficulty difficulty) {
        List<Position> open = new ArrayList<>();
        int destructible = 0;
        int reinforced = 0;
        for (int y = 1; y < H - 1; y++) {
            for (int x = 1; x < W - 1; x++) {
                Position p = new Position(x, y);
                if (grid[y][x] != '.' || reserved(p)) {
                    continue;
                }
                if (random.nextDouble() >= difficulty.blockDensity) {
                    open.add(p);
                } else if (random.nextDouble() < difficulty.reinforcedRatio) {
                    set(grid, p, 'R');
                    reinforced++;
                } else {
                    set(grid, p, 'D');
                    destructible++;
                }
            }
        }
        Collections.shuffle(open, random);
        int next = 0;
        for (; reinforced < MIN_REINFORCED && next < open.size(); next++, reinforced++) {
            set(grid, open.get(next), 'R');
        }
        for (; destructible < MIN_DESTRUCTIBLE && next < open.size(); next++, destructible++) {
            set(grid, open.get(next), 'D');
        }
    }

    /** Enemy diletakkan jauh dari player, tidak berdempetan, dan punya tetangga kosong untuk patrol. */
    private static void placeEnemies(char[][] grid, Random random, Difficulty difficulty) {
        List<Position> candidates = new ArrayList<>();
        for (int y = 1; y < H - 1; y++) {
            for (int x = 1; x < W - 1; x++) {
                Position p = new Position(x, y);
                if (grid[y][x] == '.' && p.distance(PLAYER) >= difficulty.minEnemyDistance) {
                    candidates.add(p);
                }
            }
        }
        Collections.shuffle(candidates, random);
        List<Position> placed = new ArrayList<>();
        for (Position candidate : candidates) {
            if (placed.size() < ENEMIES && hasOpenNeighbor(grid, candidate)
                    && placed.stream().allMatch(other -> other.distance(candidate) > 1)) {
                set(grid, candidate, 'E');
                placed.add(candidate);
            }
        }
    }

    private static boolean hasOpenNeighbor(char[][] grid, Position p) {
        for (Direction direction : Direction.values()) {
            Position next = p.step(direction);
            if (grid[next.y()][next.x()] == '.') {
                return true;
            }
        }
        return false;
    }

    /** Zona aman player (cukup untuk menghindari bomb pertama) serta sekitar exit dan boss. */
    private static boolean reserved(Position p) {
        return p.distance(PLAYER) <= 2 || p.distance(EXIT) <= 1 || p.distance(BOSS) <= 1;
    }

    private static void set(char[][] grid, Position p, char symbol) {
        grid[p.y()][p.x()] = symbol;
    }
}
