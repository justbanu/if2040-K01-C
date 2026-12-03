package nangor.core.map.generator;

import nangor.core.Position;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapSerializer;

import java.util.List;

/**
 * Tes TODO 20-26 (RandomMapGenerator), tanpa JUnit. Jalankan dari ROOT repo:
 *   javac -d out $(find src -name '*.java')
 *   java -ea -cp out nangor.core.map.generator.RandomMapGeneratorTest
 */
public class RandomMapGeneratorTest {

    public static void main(String[] args) throws Exception {
        RandomMapGenerator gen = new RandomMapGenerator();

        // 1. Seed sama + difficulty sama = map sama persis (untuk Restart, F00.4).
        for (Difficulty d : Difficulty.values()) {
            List<String> a = MapSerializer.toLines(gen.generate(777L, d).map());
            List<String> b = MapSerializer.toLines(gen.generate(777L, d).map());
            assert a.equals(b) : "seed sama harus menghasilkan map sama (" + d + ")";
        }
        System.out.println("OK seed sama -> map sama");

        // 2. Banyak seed: semua harus valid dan memenuhi aturan generator.
        int totalAttempts = 0;
        int runs = 0;
        for (Difficulty d : Difficulty.values()) {
            for (long seed = 1; seed <= 200; seed++) {
                GeneratedMap g = gen.generate(seed, d); // melempar exception kalau gagal 50x
                checkRules(g.map(), d);
                totalAttempts += g.attempts();
                runs++;
            }
        }
        System.out.printf("OK 600 map valid, rata-rata %.2f percobaan per map%n", totalAttempts / (double) runs);

        // 3. Seed berbeda biasanya menghasilkan map berbeda.
        assert !MapSerializer.toLines(gen.generate(1L, Difficulty.NORMAL).map())
                .equals(MapSerializer.toLines(gen.generate(2L, Difficulty.NORMAL).map()));
        System.out.println("OK seed beda -> map beda");

        System.out.println("Semua tes RANDOM MAP GENERATOR lulus.");
    }

    private static void checkRules(MapDefinition map, Difficulty d) {
        List<String> lines = MapSerializer.toLines(map);
        String all = String.join("", lines);

        assert map.getPlayerSpawn().equals(new Position(1, 1));
        assert map.getEnemySpawns().size() == 5;
        assert all.chars().filter(c -> c == 'D').count() >= 8 : "minimal 8 block D";

        // Zona aman Player harus kosong.
        assert lines.get(1).charAt(2) == '.' && lines.get(2).charAt(1) == '.' : "zona aman Player terisi";

        // Enemy tidak menempel satu sama lain dan cukup jauh dari Player.
        List<Position> enemies = map.getEnemySpawns();
        for (int i = 0; i < enemies.size(); i++) {
            assert enemies.get(i).manhattan(map.getPlayerSpawn()) >= d.minEnemyDistance() / 2;
            for (int j = i + 1; j < enemies.size(); j++) {
                assert enemies.get(i).manhattan(enemies.get(j)) > 1 : "enemy berdempetan";
            }
        }
    }
}
