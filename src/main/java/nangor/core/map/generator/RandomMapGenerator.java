package nangor.core.map.generator;

import nangor.core.Direction;
import nangor.core.Position;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.core.map.MapValidationException;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Queue;
import java.util.Random;

/**
 * Pembuat map random (bonus kreativitas). Prinsip: BANGUN grid karakter -> ubah jadi baris teks ->
 * MapLoader.fromLines (yang sudah memvalidasi) -> kalau gagal, coba lagi dengan angka acak berikutnya.
 * Jadi validitas dijamin oleh MapValidator yang sama dengan map biasa.
 *
 * Seed: `new Random(seed)` -> seed yang sama + Difficulty yang sama = map yang sama.
 *
 * Susunan map (0-based, x = kolom, y = baris), seperti Bomberman klasik:
 *   - tepi = '#'
 *   - "pilar" '#' di setiap tile dengan x genap dan y genap (kecuali tepi) -> membuat lorong teratur
 *   - Player spawn di (1,1) dan 2 tile di dekatnya dikosongkan (zona aman)
 *   - Exit & Boss di sisi seberang, area boss dikosongkan dari block
 *   - 5 Enemy di tile lantai yang jauh dari Player
 *   - sisa lantai diisi block D (dan sebagian R) sesuai Difficulty
 */
public class RandomMapGenerator {

    public static final int MAX_ATTEMPTS = 50;
    private static final int ENEMY_COUNT = 5;
    private static final int MIN_DESTRUCTIBLE = 8;

    private static final int W = MapDefinition.WIDTH;
    private static final int H = MapDefinition.HEIGHT;

    // Posisi tetap (tidak acak), jadi cukup dihitung sekali.
    private static final Position PLAYER = new Position(1, 1);              // pojok kiri atas
    private static final Position EXIT = new Position(W - 2, 1);            // pojok kanan atas
    private static final Position BOSS = notOnPillar(new Position(W - 4, H - 3)); // kanan bawah

    /** Seed acak berdasarkan waktu. */
    public GeneratedMap generate(Difficulty difficulty) throws MapGenerationException {
        return generate(System.nanoTime(), difficulty);
    }

    /**
     * Bangun map acak sampai lolos validasi, paling banyak MAX_ATTEMPTS kali.
     * Percobaan ke-n selalu memakai seed + n, jadi seed yang sama selalu menghasilkan map yang sama.
     */
    public GeneratedMap generate(long seed, Difficulty difficulty) throws MapGenerationException {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            Random random = new Random(seed + attempt);
            char[][] grid = buildGrid(random, difficulty);
            try {
                MapDefinition map = MapLoader.fromLines(toLines(grid));
                return new GeneratedMap(map, seed, difficulty, attempt);
            } catch (MapValidationException e) {
                // Map ini tidak valid (mis. enemy kurang dari 5) -> coba lagi, jangan crash.
            }
        }
        throw new MapGenerationException("Gagal membuat map valid setelah " + MAX_ATTEMPTS + " percobaan");
    }

    /** Susun grid lengkap. Urutan penting: block ditebar SEBELUM enemy supaya enemy hanya di lantai. */
    private char[][] buildGrid(Random random, Difficulty difficulty) {
        char[][] g = new char[H][W];
        fillFrameAndPillars(g);
        placePlayerExitBoss(g);
        scatterBlocks(g, random, difficulty);
        placeEnemies(g, random, difficulty);
        return g;
    }

    /** Isi lantai, lalu tembok di tepi dan pilar di tiap (x genap, y genap). */
    private void fillFrameAndPillars(char[][] g) {
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                boolean border = x == 0 || y == 0 || x == W - 1 || y == H - 1;
                if (border || isPillar(x, y)) {
                    g[y][x] = '#';
                } else {
                    g[y][x] = '.';
                }
            }
        }
    }

    /** Taruh P, X, B di posisi tetapnya. Zona di sekitarnya dijaga oleh isReserved(). */
    private void placePlayerExitBoss(char[][] g) {
        set(g, PLAYER, 'P');
        set(g, EXIT, 'X');
        set(g, BOSS, 'B');
    }

    /** Tebar block D/R di lantai yang tidak dicadangkan, lalu pastikan ada minimal 8 'D'. */
    private void scatterBlocks(char[][] g, Random random, Difficulty difficulty) {
        List<Position> emptyFloor = new ArrayList<>(); // lantai yang tetap kosong, cadangan untuk 'D' tambahan
        int destructible = 0;

        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                Position p = new Position(x, y);
                if (g[y][x] != '.' || isReserved(p)) {
                    continue;
                }
                if (random.nextDouble() < difficulty.blockDensity()) {
                    if (random.nextDouble() < difficulty.reinforcedRatio()) {
                        g[y][x] = 'R';
                    } else {
                        g[y][x] = 'D';
                        destructible++;
                    }
                } else {
                    emptyFloor.add(p);
                }
            }
        }

        // Block D dibutuhkan untuk Power-Up, jadi jangan sampai terlalu sedikit.
        Collections.shuffle(emptyFloor, random);
        for (int i = 0; destructible < MIN_DESTRUCTIBLE && i < emptyFloor.size(); i++) {
            set(g, emptyFloor.get(i), 'D');
            destructible++;
        }
    }

    /**
     * Taruh tepat 5 'E' di lantai yang cukup jauh (jarak jalur) dari Player dan tidak saling menempel.
     * Kalau kandidat habis sebelum 5, map ini akan ditolak validator dan generate() mencoba lagi.
     */
    private void placeEnemies(char[][] g, Random random, Difficulty difficulty) {
        int[][] dist = distancesFrom(g, PLAYER);

        List<Position> candidates = new ArrayList<>();
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (g[y][x] == '.' && dist[y][x] >= difficulty.minEnemyDistance()) {
                    candidates.add(new Position(x, y));
                }
            }
        }
        Collections.shuffle(candidates, random);

        List<Position> placed = new ArrayList<>();
        for (Position c : candidates) {
            if (placed.size() == ENEMY_COUNT) {
                break;
            }
            if (touchesAny(c, placed)) {
                continue; // dua enemy berdempetan terlalu sulit di awal permainan
            }
            set(g, c, 'E');
            placed.add(c);
        }
    }

    /**
     * BFS: jumlah langkah dari start ke setiap sel. Block D/R dianggap bisa dilewati
     * (bisa dibom), sama seperti MapValidator.canReach. -1 = tidak terjangkau.
     */
    private int[][] distancesFrom(char[][] g, Position start) {
        int[][] dist = new int[H][W];
        for (int[] row : dist) {
            Arrays.fill(row, -1);
        }

        Queue<Position> queue = new ArrayDeque<>();
        dist[start.y()][start.x()] = 0;
        queue.add(start);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (Direction d : Direction.values()) {
                Position next = current.translate(d);
                boolean inside = next.x() >= 0 && next.x() < W && next.y() >= 0 && next.y() < H;
                if (inside && dist[next.y()][next.x()] == -1 && g[next.y()][next.x()] != '#') {
                    dist[next.y()][next.x()] = dist[current.y()][current.x()] + 1;
                    queue.add(next);
                }
            }
        }
        return dist;
    }

    // --- Method bantu ---

    private static boolean isPillar(int x, int y) {
        return x % 2 == 0 && y % 2 == 0;
    }

    /** Kalau p jatuh di pilar, geser 1 ke kiri (x ganjil pasti bukan pilar). */
    private static Position notOnPillar(Position p) {
        if (isPillar(p.x(), p.y())) {
            return new Position(p.x() - 1, p.y());
        }
        return p;
    }

    /** Tile yang tidak boleh diisi block: zona aman Player, dan sekitar Exit/Boss (jarak <= 1). */
    private boolean isReserved(Position p) {
        return p.manhattan(PLAYER) <= 1 || p.manhattan(EXIT) <= 1 || p.manhattan(BOSS) <= 1;
    }

    private boolean touchesAny(Position p, List<Position> others) {
        for (Position o : others) {
            if (p.manhattan(o) <= 1) {
                return true;
            }
        }
        return false;
    }

    private void set(char[][] g, Position p, char symbol) {
        g[p.y()][p.x()] = symbol;
    }

    /** Grid -> baris teks. */
    private List<String> toLines(char[][] g) {
        List<String> lines = new ArrayList<>();
        for (char[] row : g) lines.add(new String(row));
        return lines;
    }
}
