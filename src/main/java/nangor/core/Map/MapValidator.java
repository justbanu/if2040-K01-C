package nangor.core.map;

import nangor.core.Direction;
import nangor.core.Position;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

//F00.3 cek aturan map
public class MapValidator {

    public static void validate(MapDefinition map) throws MapValidationException {
        // a. Titik wajib harus ada.
        if (map.getPlayerSpawn() == null || map.getBossSpawn() == null || map.getExit() == null) {
            throw new MapValidationException("Map harus punya tepat 1 Player, 1 Boss, 1 Exit");
        }

        // b. Tepat 5 Normal Enemy.
        if (map.getEnemySpawns().size() != 5) {
            throw new MapValidationException("Map harus punya tepat 5 Normal Enemy");
        }

        // c. Semua spawn dan exit harus di tile yang bisa dilewati.
        List<Position> mustBeWalkable = new ArrayList<>(map.getEnemySpawns());
        mustBeWalkable.add(map.getPlayerSpawn());
        mustBeWalkable.add(map.getBossSpawn());
        mustBeWalkable.add(map.getExit());
        for (Position p : mustBeWalkable) {
            if (!map.isWalkable(p)) {
                throw new MapValidationException("Titik spawn harus berada di tile yang bisa dilewati");
            }
        }
        // (Spawn tidak mungkin bertumpuk: satu tile hanya berisi satu simbol.)

        // d. Player harus bisa mencapai Boss dan Exit.
        if (!canReach(map, map.getPlayerSpawn(), map.getBossSpawn())) {
            throw new MapValidationException("Tidak ada jalur dari Player ke Boss");
        }
        if (!canReach(map, map.getPlayerSpawn(), map.getExit())) {
            throw new MapValidationException("Tidak ada jalur dari Player ke Exit");
        }
    }

    // true kalo bisa sampai goal (BFS)
    static boolean canReach(MapDefinition map, Position start, Position goal) {
        Queue<Position> queue = new ArrayDeque<>();  // antrian posisi yang akan dikunjungi
        Set<Position> visited = new HashSet<>();     // posisi yang sudah pernah dimasukkan antrian
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            if (current.equals(goal)) {
                return true;
            }

            for (Direction d : Direction.values()) {
                Position next = current.translate(d);
                if (map.inBounds(next) && !visited.contains(next) && isPassable(map.getTile(next))) {
                    visited.add(next);
                    queue.add(next);
                }
            }
        }
        return false; // semua tile yang bisa dicapai sudah dicek, goal tidak ketemu
    }

    // true kalo tile bisa dilewati (lantai atau block yang bisa dihancurkan)
    private static boolean isPassable(Tile tile) {
        return tile.isWalkable() || tile instanceof DestructibleBlock;
    }
}
