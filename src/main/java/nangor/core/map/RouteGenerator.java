package nangor.core.map;

import nangor.core.Direction;
import nangor.core.Position;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * GreenGardenConfig hanya berlaku untuk map spek. Untuk map buatan pemain / random, rute patrol,
 * enemy bertipe chase, dan area boss harus dihitung otomatis dari map. Itu tugas class ini.
 * EnemyManager sebaiknya selalu memakai class ini (hapus hardcode GreenGardenConfig.routeFor
 * kalau hasilnya sudah bagus untuk map default juga).
 */
public class RouteGenerator {

    public static final int MAX_ROUTE_LENGTH = 4;

    /** Kotak area (inklusif). */
    public record Area(Position min, Position max) {
        public boolean contains(Position p) {
            return p.x() >= min.x() && p.x() <= max.x() && p.y() >= min.y() && p.y() <= max.y();
        }
    }

    /**
     * Rute patrol pendek (2-3 tile) bolak-balik dari titik spawn enemy.
     * Langkah:
     *   1. Untuk tiap arah di Direction.values(): mulai dari spawn, maju selama tile berikutnya
     *      walkable (map.isWalkable) dan belum melewati MAX_ROUTE_LENGTH langkah. Catat panjangnya
     *      dan posisi ujungnya.
     *   2. Pilih arah dengan langkah TERPANJANG (kalau seri, boleh acak pakai Random yang di-inject).
     *   3. Panjang rute = random.nextInt(2) + 2 (2 atau 3 tile), dipotong sampai panjang arah
     *      terpilih. Rute = List.of(spawn, ujung).
     *   4. Kalau semua arah panjangnya 0 (enemy terkurung block) -> List.of(spawn, spawn).
     * Catatan: PatrolEnemy.patrolStep dengan rute spawn->spawn harus tidak error (diam saja).
     *
     * @param map map
     * @param spawn titik spawn enemy
     * @param random sumber acak (agar map yang sama seed-nya menghasilkan rute sama)
     * @return rute (minimal 2 titik)
     */
    public static List<Position> routeFor(MapDefinition map, Position spawn, Random random) {
        int bestLength = 0;
        List<Direction> bestDirs = new ArrayList<>(); // arah dengan panjang terbaik (bisa seri)

        for (Direction d : Direction.values()) {
            // Hitung berapa langkah lurus yang bisa ditempuh, paling jauh MAX_ROUTE_LENGTH.
            Position end = spawn;
            int length = 0;
            while (length < MAX_ROUTE_LENGTH && map.isWalkable(end.translate(d))) {
                end = end.translate(d);
                length++;
            }

            if (length > bestLength) {
                bestLength = length;
                bestDirs.clear();
                bestDirs.add(d);
            } else if (length == bestLength && length > 0) {
                bestDirs.add(d);
            }
        }

        if (bestDirs.isEmpty()) {
            return List.of(spawn, spawn); // terkurung block: enemy diam di tempat
        }
        Direction dir = bestDirs.get(random.nextInt(bestDirs.size())); // seri -> pilih acak

        // Rute pendek: 2 atau 3 tile, tapi tidak melebihi panjang arah yang terpilih.
        int steps = Math.min(random.nextInt(2) + 2, bestLength);
        Position end = spawn;
        for (int i = 0; i < steps; i++) {
            end = end.translate(dir);
        }
        return List.of(spawn, end);
    }

    /**
     * Pilih indeks enemy yang bertipe CHASE.
     * Ambil `count` indeks acak berbeda dari 0 .. total-1. Hint: buat List<Integer> 0..total-1,
     * Collections.shuffle(list, random), ambil count pertama ke dalam Set.
     *
     * @param total jumlah enemy (5)
     * @param count jumlah chase (dari Difficulty)
     * @param random sumber acak
     * @return himpunan indeks chase
     */
    public static Set<Integer> pickChaseIndexes(int total, int count, Random random) {
        List<Integer> indexes = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            indexes.add(i);
        }
        Collections.shuffle(indexes, random);

        int n = Math.min(count, total); // jaga-jaga kalau count lebih besar dari jumlah enemy
        return new HashSet<>(indexes.subList(0, n));
    }

    /**
     * Area pertarungan boss = kotak radius 2 di sekitar spawn boss, dipotong agar
     * tetap di dalam grid (jangan sampai min < 0 atau max melewati WIDTH-1 / HEIGHT-1).
     * Dipakai Draco supaya tidak keluar area (aturan spek) dan oleh generator untuk mengosongkan area.
     *
     * @param map map
     * @return area boss
     */
    public static Area bossArea(MapDefinition map) {
        Position boss = map.getBossSpawn();
        int radius = 2;

        // Math.max / Math.min memotong kotak supaya tidak keluar grid.
        int minX = Math.max(0, boss.x() - radius);
        int minY = Math.max(0, boss.y() - radius);
        int maxX = Math.min(MapDefinition.WIDTH - 1, boss.x() + radius);
        int maxY = Math.min(MapDefinition.HEIGHT - 1, boss.y() + radius);

        return new Area(new Position(minX, minY), new Position(maxX, maxY));
    }
}
