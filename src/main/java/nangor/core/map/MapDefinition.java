package nangor.core.map;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Konfigurasi map yang sudah tervalidasi dan immutable. Setiap restart membangun entitas baru darinya. */
public final class MapDefinition {
    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    private final List<String> rows;
    private final Position playerSpawn;
    private final Position bossSpawn;
    private final Position exit;
    private final Position remote;
    private final List<EnemySpec> enemies;
    private final Arena arena;
    private final Map<Position, PowerUpType> powerUps;
    /** Spawn P2 pada map PvP; null pada map biasa. */
    private final Position secondSpawn;

    MapDefinition(List<String> rows, Position playerSpawn, Position bossSpawn, Position exit, Position remote,
                  List<EnemySpec> enemies, Arena arena, Map<Position, PowerUpType> powerUps) {
        this(rows, playerSpawn, bossSpawn, exit, remote, enemies, arena, powerUps, null);
    }

    /** Map PvP: dua spawn, tanpa boss, exit, Remote jaminan, maupun enemy. */
    MapDefinition(List<String> rows, Position playerSpawn, Position secondSpawn) {
        this(rows, playerSpawn, null, null, null, List.of(), null, Map.of(), secondSpawn);
    }

    private MapDefinition(List<String> rows, Position playerSpawn, Position bossSpawn, Position exit, Position remote,
                          List<EnemySpec> enemies, Arena arena, Map<Position, PowerUpType> powerUps,
                          Position secondSpawn) {
        this.secondSpawn = secondSpawn;
        this.rows = List.copyOf(rows);
        this.playerSpawn = playerSpawn;
        this.bossSpawn = bossSpawn;
        this.exit = exit;
        this.remote = remote;
        this.enemies = List.copyOf(enemies);
        this.arena = arena;
        Map<Position, PowerUpType> items = new LinkedHashMap<>();
        if (remote != null) {
            items.put(remote, PowerUpType.REMOTE);
        }
        items.putAll(powerUps);
        this.powerUps = java.util.Collections.unmodifiableMap(items);
    }

    public static boolean inside(Position p) {
        return p.x() >= 0 && p.y() >= 0 && p.x() < WIDTH && p.y() < HEIGHT;
    }

    public List<String> rows() { return rows; }
    public Position playerSpawn() { return playerSpawn; }
    public Position secondSpawn() { return secondSpawn; }
    public boolean pvp() { return secondSpawn != null; }
    public Position bossSpawn() { return bossSpawn; }
    public Position exit() { return exit; }
    /** Remote Detonator yang dijamin tersedia. */
    public Position remote() { return remote; }
    public List<EnemySpec> enemies() { return enemies; }
    public Arena arena() { return arena; }
    /** Seluruh power-up awal, termasuk Remote Detonator. */
    public Map<Position, PowerUpType> powerUps() { return powerUps; }

    /** Baris map beserta simbol power-up, untuk disunting atau disimpan. */
    public List<String> editableRows() {
        List<String> result = new ArrayList<>(rows);
        powerUps.forEach((p, type) -> {
            char[] row = result.get(p.y()).toCharArray();
            row[p.x()] = type.symbol;
            result.set(p.y(), new String(row));
        });
        return List.copyOf(result);
    }
}
