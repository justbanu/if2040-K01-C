package nangor.core.rules;

import java.util.ArrayList;
import java.util.List;
import nangor.core.map.MapDefinition;
import nangor.core.map.Position;
import nangor.core.map.PowerUpType;
import nangor.core.world.World;

/** PvP: power-up acak muncul tiap 5–8 detik di tile lantai kosong, paling banyak MAX_POWER_UPS sekaligus. */
final class PowerUpSpawner {
    private final World world;
    private long nextSpawn;

    PowerUpSpawner(World world) {
        this.world = world;
        scheduleNext();
    }

    void update() {
        if (world.now() < nextSpawn) {
            return;
        }
        scheduleNext();
        if (world.powerUps().size() >= PvpRules.MAX_POWER_UPS) {
            return;
        }
        List<Position> free = freeTiles();
        if (!free.isEmpty()) {
            PowerUpType[] types = PowerUpType.values();
            world.powerUps().put(free.get(world.random().nextInt(free.size())),
                    types[world.random().nextInt(types.length)]);
        }
    }

    /** nextSpawn = sekarang + 5 dtk + random * 3 dtk, dihitung ulang tiap kemunculan. */
    private void scheduleNext() {
        nextSpawn = world.now() + PvpRules.POWER_UP_MIN_DELAY_MILLIS
                + (long) (world.random().nextDouble() * PvpRules.POWER_UP_EXTRA_DELAY_MILLIS);
    }

    /** Bukan tembok/block, bomb, power-up lain, atau tile pemain. */
    private List<Position> freeTiles() {
        List<Position> free = new ArrayList<>();
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            for (int x = 0; x < MapDefinition.WIDTH; x++) {
                Position p = new Position(x, y);
                if (world.walkable(p) && world.bombAt(p) == null && !world.powerUps().containsKey(p)
                        && world.playerAt(p) == null) {
                    free.add(p);
                }
            }
        }
        return free;
    }
}
