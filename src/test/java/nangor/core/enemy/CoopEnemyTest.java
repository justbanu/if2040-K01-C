package nangor.core.enemy;

import nangor.core.Player;
import nangor.core.Position;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;

import java.nio.file.Path;
import java.util.List;

/**
 * Tes co-op (B04) untuk enemy, tanpa JUnit. Jalankan dari ROOT repo:
 *   java -ea -cp out nangor.core.enemy.CoopEnemyTest
 */
public class CoopEnemyTest {

    public static void main(String[] args) throws Exception {
        MapDefinition map = MapLoader.load(Path.of("config", "green_garden.map"));

        // 1. ChaseEnemy mengejar Player TERDEKAT. Enemy index 3 (chase) spawn di (1,8).
        EnemyManager manager = new EnemyManager(map);
        ChaseEnemy chaser = (ChaseEnemy) manager.getEnemies().get(3);
        Player far = new Player(new Position(5, 8), 3);  // jarak 4: di luar deteksi
        Player near = new Player(new Position(3, 8), 3); // jarak 2: dikejar
        chaser.update(0.5, map, List.of(far, near));
        assert chaser.isChasing();
        assert chaser.getPosition().equals(new Position(2, 8)) : "harus melangkah ke Player terdekat";
        System.out.println("OK chase mengejar Player terdekat");

        // 2. Player mati diabaikan: kalau 'near' mati, 'far' (jarak 3 dari (2,8)) yang dikejar.
        while (near.isAlive()) near.takeDamage();
        chaser.update(0.5, map, List.of(far, near));
        assert chaser.isChasing() && chaser.getPosition().equals(new Position(3, 8));
        System.out.println("OK Player mati tidak dikejar");

        // 3. Kontak: dua Player di tile yang sama dengan enemy -> dua-duanya kena.
        Player a = new Player(chaser.getPosition(), 3);
        Player b = new Player(chaser.getPosition(), 3);
        chaser.checkContact(List.of(a, b));
        assert a.getLives() == 2 && b.getLives() == 2;
        System.out.println("OK kontak mengenai kedua Player");

        // 4. Semua Player mati: semua musuh (termasuk Draco) tetap jalan tanpa error.
        Player dead1 = new Player(new Position(1, 1), 0);
        Player dead2 = new Player(new Position(1, 2), 0);
        for (int i = 0; i < 400; i++) manager.update(0.05, map, List.of(dead1, dead2));
        System.out.println("OK semua Player mati tidak membuat error");

        // 5. Draco: dua Player di sebelahnya, 60 detik simulasi. Tiap serangan maksimal 1 damage
        //    per Player, jadi nyawa tidak pernah turun lebih dari 1 dalam satu tick.
        Draco draco = new Draco(map.getBossSpawn());
        Player left = new Player(new Position(9, 7), 1000);
        Player right = new Player(new Position(11, 7), 1000);
        for (int i = 0; i < 1200; i++) {
            int l = left.getLives(), r = right.getLives();
            draco.update(0.05, map, List.of(left, right));
            assert l - left.getLives() <= 2 && r - right.getLives() <= 2; // serangan + kontak
        }
        assert left.getLives() < 1000 || right.getLives() < 1000 : "Draco harus menyerang";
        System.out.printf("OK Draco menyerang kedua Player (nyawa kiri %d, kanan %d)%n",
                left.getLives(), right.getLives());

        System.out.println("Semua tes CO-OP ENEMY lulus.");
    }
}
