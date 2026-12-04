package nangor.core.rules;

import java.util.Optional;
import nangor.core.entity.Player;
import nangor.core.map.Pathfinder;
import nangor.core.map.Position;
import nangor.core.world.World;

/** Mencari tile kosong terdekat dari titik spawn (F01.2.4). */
final class RespawnService {
    private final World world;

    RespawnService(World world) {
        this.world = world;
    }

    Optional<Position> freeTile(Player actor) {
        return Pathfinder.nearest(world.map().playerSpawn(), world::walkable, p -> free(p, actor));
    }

    /** Spawn pemain tambahan: tidak boleh menimpa pemain lain, power-up, atau pintu keluar. */
    Optional<Position> joiningTile() {
        return Pathfinder.nearest(world.map().playerSpawn(), world::walkable,
                p -> free(p, null) && !world.powerUps().containsKey(p) && !p.equals(world.map().exit()));
    }

    private boolean free(Position p, Player actor) {
        Player occupant = world.playerAt(p);
        return world.walkable(p) && world.bombAt(p) == null && world.enemyAt(p) == null
                && (occupant == null || occupant == actor);
    }
}
