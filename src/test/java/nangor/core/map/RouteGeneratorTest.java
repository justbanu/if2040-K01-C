package nangor.core.map;

import nangor.core.Position;
import nangor.core.map.generator.Difficulty;
import nangor.core.map.generator.RandomMapGenerator;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Tes TODO 17-19 (RouteGenerator), tanpa JUnit. Jalankan dari ROOT repo:
 *   javac -d out $(find src -name '*.java')
 *   java -ea -cp out nangor.core.map.RouteGeneratorTest
 */
public class RouteGeneratorTest {

    public static void main(String[] args) throws Exception {
        MapDefinition garden = MapLoader.load(Path.of("config", "green_garden.map"));

        // 1. Rute di Green Garden: semua titik lurus, walkable, paling jauh 3 langkah.
        checkRoutes(garden, new Random(1));
        System.out.println("OK rute Green Garden valid");

        // 2. Rute di 300 map random juga valid.
        RandomMapGenerator gen = new RandomMapGenerator();
        for (Difficulty d : Difficulty.values()) {
            for (long seed = 1; seed <= 100; seed++) {
                checkRoutes(gen.generate(seed, d).map(), new Random(seed));
            }
        }
        System.out.println("OK rute 300 map random valid");

        // 3. Seed sama -> rute sama.
        Position spawn = garden.getEnemySpawns().get(0);
        assert RouteGenerator.routeFor(garden, spawn, new Random(9))
                .equals(RouteGenerator.routeFor(garden, spawn, new Random(9)));

        // 4. Enemy terkurung -> rute spawn->spawn (diam).
        Position trapped = new Position(9, 3); // enemy 0 di Green Garden
        List<String> boxed = new java.util.ArrayList<>(MapSerializer.toLines(garden));
        boxed.set(3, replaceAt(replaceAt(boxed.get(3), 8, 'D'), 10, '#')); // kiri D, kanan sudah '#'
        boxed.set(2, replaceAt(boxed.get(2), 9, 'D'));                    // atas
        boxed.set(4, replaceAt(boxed.get(4), 9, 'D'));                    // bawah
        MapDefinition boxedMap = MapLoader.fromLines(boxed);
        assert RouteGenerator.routeFor(boxedMap, trapped, new Random(1)).equals(List.of(trapped, trapped));
        System.out.println("OK enemy terkurung diam di tempat");

        // 5. pickChaseIndexes: jumlah tepat, semua di rentang 0..4.
        Set<Integer> chase = RouteGenerator.pickChaseIndexes(5, 3, new Random(4));
        assert chase.size() == 3;
        for (int i : chase) assert i >= 0 && i < 5;
        assert RouteGenerator.pickChaseIndexes(5, 9, new Random(4)).size() == 5 : "count lebih besar dari total";
        System.out.println("OK pickChaseIndexes");

        // 6. bossArea: kotak radius 2 di (10,7), dipotong di tepi bawah (y maks 9).
        RouteGenerator.Area area = RouteGenerator.bossArea(garden);
        assert area.min().equals(new Position(8, 5));
        assert area.max().equals(new Position(12, 9));
        assert area.contains(garden.getBossSpawn()) && !area.contains(new Position(7, 7));
        System.out.println("OK bossArea");

        System.out.println("Semua tes ROUTE GENERATOR lulus.");
    }

    private static void checkRoutes(MapDefinition map, Random random) {
        for (Position spawn : map.getEnemySpawns()) {
            List<Position> route = RouteGenerator.routeFor(map, spawn, random);
            Position a = route.get(0);
            Position b = route.get(1);
            assert a.equals(spawn);
            assert a.x() == b.x() || a.y() == b.y() : "rute harus lurus";
            assert a.manhattan(b) <= 3 : "rute paling panjang 3 tile";
            for (int x = Math.min(a.x(), b.x()); x <= Math.max(a.x(), b.x()); x++) {
                for (int y = Math.min(a.y(), b.y()); y <= Math.max(a.y(), b.y()); y++) {
                    assert map.isWalkable(new Position(x, y)) : "rute terhalang di " + x + "," + y;
                }
            }
        }
    }

    private static String replaceAt(String s, int index, char c) {
        return s.substring(0, index) + c + s.substring(index + 1);
    }
}
