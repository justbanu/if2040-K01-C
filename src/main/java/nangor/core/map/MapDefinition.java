package nangor.core.map;

import nangor.core.BombType;
import nangor.core.Direction;
import nangor.core.Position;

import java.util.ArrayList;
import java.util.List;

/**
 * Map 14 x 10
 * Grid disimpan sebagai grid[y][x] (tips n trik pak soni coy)
 */
public class MapDefinition {

    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    private final Tile[][] grid;
    private final Position playerSpawn;
    private final List<Position> enemySpawns; // ada 5
    private final Position bossSpawn;
    private final Position exit;

public MapDefinition(Tile[][] grid, Position playerSpawn, List<Position> enemySpawns, Position bossSpawn, Position exit) {
        this.grid = grid;
        this.playerSpawn = playerSpawn;
        this.enemySpawns = List.copyOf(enemySpawns);
        this.bossSpawn = bossSpawn;
        this.exit = exit;
    }

    public Position getPlayerSpawn() { return playerSpawn; }

    /**
     * Spawn Player 2 untuk mode co-op (B04): tile walkable pertama di sebelah 'P'.
     * File .map tidak perlu simbol baru. Kalau 'P' dikelilingi block, Player 2 mulai di tile yang sama.
     */
    public Position getPlayer2Spawn() {
        for (Direction d : Direction.values()) {
            Position next = playerSpawn.translate(d);
            if (isWalkable(next)) {
                return next;
            }
        }
        return playerSpawn;
    }

    public List<Position> getEnemySpawns() { return enemySpawns; }

    public Position getBossSpawn() { return bossSpawn; }

    public Position getExit() { return exit; }

    // true kalau p berada dalam grid 
    public boolean inBounds(Position p) {
        boolean xOk = p.x() >= 0 && p.x() < WIDTH;
        boolean yOk = p.y() >= 0 && p.y() < HEIGHT;
        return xOk && yOk;
    }

    // tile di posisi p, p harus dalam grid. 
    public Tile getTile(Position p) {
        return grid[p.y()][p.x()];
    }

    // true kalau Player/Enemy boleh berdiri di p sekarang
    public boolean isWalkable(Position p) {
        if (!inBounds(p)) {
            return false;
        }
        return getTile(p).isWalkable();
    }

    /**
     * Kumpulkan tile berurutan dari `from` ke arah `dir`, paling banyak `maxRange` tile.
     * Berhenti SEBELUM tile yang di luar grid atau yang menghentikan ledakan (tembok/block).
     * `from` sendiri tidak ikut. Dipakai serangan garis lurus boss.
     *
     * @param maxRange jumlah tile maksimum (pakai 100 untuk "sampai ujung")
     * @return daftar posisi, dari yang terdekat
     */
    public List<Position> tilesInLine(Position from, Direction dir, int maxRange) {
        List<Position> result = new ArrayList<>();
        Position current = from;

        for (int i = 0; i < maxRange; i++) {
            current = current.translate(dir);

            if (!inBounds(current) || getTile(current).blocksExplosion()) {
                break; // stop di tile atau out of bounds
            }
            result.add(current);
        }
        return result;
    }

    // Ledakan kena tile di p
    public void hitTile(Position p, BombType type) {
        if (!inBounds(p)) {
            return;
        }
        getTile(p).onExplosion(type);
    }
}
