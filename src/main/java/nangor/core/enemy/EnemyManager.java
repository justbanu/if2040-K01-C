package nangor.core.enemy;

import nangor.core.BombType;
import nangor.core.Player;
import nangor.core.Position;
import nangor.core.map.MapDefinition;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pengelola semua musuh (5 Normal Enemy + Draco). Ini "pintu" yang dipakai teman-teman:
 *   - game loop memanggil update() tiap tick
 *   - Explosion memanggil applyExplosionAt()
 *   - Score memanggil collectNewScore()
 *   - Game Flow memanggil allDefeated() untuk menentukan WIN
 *
 * Konkurensi (thread) belum dipakai. Cukup satu thread game loop yang memanggil update().
 */
public class EnemyManager {

    private final List<Enemy> enemies = new ArrayList<>(); // 5 normal enemy + Draco
    private Draco boss;
    private final Set<Enemy> alreadyScored = new HashSet<>();

    /** Buat semua musuh dari data map yang sudah valid. */
    public EnemyManager(MapDefinition map) {
        List<Position> spawns = map.getEnemySpawns();

        for (int i = 0; i < spawns.size(); i++) {
            Position spawn = spawns.get(i);
            List<Position> route = GreenGardenConfig.routeFor(i);

            if (GreenGardenConfig.CHASE_INDEXES.contains(i)) {
                enemies.add(new ChaseEnemy(spawn, route));
            } else {
                enemies.add(new PatrolEnemy(spawn, route));
            }
        }

        boss = new Draco(map.getBossSpawn());
        enemies.add(boss);
    }

    public List<Enemy> getEnemies() { return List.copyOf(enemies); }

    public Draco getBoss() { return boss; }

    /**
     * Update semua musuh yang masih hidup. Tiap subclass bergerak dengan caranya sendiri.
     * @param players single player: List.of(p1), co-op: List.of(p1, p2)
     */
    public void update(double dt, MapDefinition map, List<Player> players) {
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) {
                enemy.update(dt, map, players);
            }
        }
    }

    /** Ledakan mengenai tile `pos`: semua musuh hidup di tile itu terkena. */
    public void applyExplosionAt(Position pos, BombType type) {
        for (Enemy enemy : enemies) {
            if (!enemy.isAlive() || !enemy.getPosition().equals(pos)) {
                continue;
            }
            if (enemy == boss) {
                boss.takeBombDamage(type); // boss hanya kena saat rentan
            } else {
                enemy.takeDamage(1);       // Normal Enemy selalu kena (1 nyawa)
            }
        }
    }

    /**
     * Total skor BARU dari musuh yang kalah sejak panggilan terakhir.
     * Set `alreadyScored` mencegah skor musuh yang sama dihitung dua kali.
     */
    public int collectNewScore() {
        int total = 0;
        for (Enemy enemy : enemies) {
            if (!enemy.isAlive() && !alreadyScored.contains(enemy)) {
                total += enemy.getScoreValue();
                alreadyScored.add(enemy);
            }
        }
        return total;
    }

    /** true kalau SEMUA musuh (5 normal + boss) sudah kalah. */
    public boolean allDefeated() {
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) {
                return false;
            }
        }
        return true;
    }
}
