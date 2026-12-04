package nangor.core.rules;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import nangor.core.bomb.Bomb;
import nangor.core.bomb.Explosion;
import nangor.core.event.EventBus;
import nangor.core.event.GameEvent;
import nangor.core.map.Block;
import nangor.core.map.Direction;
import nangor.core.map.MapDefinition;
import nangor.core.map.Position;
import nangor.core.map.PowerUpType;
import nangor.core.world.World;

/** F03/F04: penyebaran ledakan, penghancuran block, drop power-up, dan chain reaction. */
public final class ExplosionSystem {
    public static final double DROP_CHANCE = 0.30;

    private final World world;
    private final EventBus<GameEvent> events;

    ExplosionSystem(World world, EventBus<GameEvent> events) {
        this.world = world;
        this.events = events;
    }

    /** Antrean iteratif: tiap bomb meledak tepat sekali sehingga chain selalu berhenti. */
    public void detonate(List<Bomb> triggers) {
        ArrayDeque<Bomb> queue = new ArrayDeque<>(triggers);
        Set<Long> queued = new HashSet<>();
        triggers.forEach(b -> queued.add(b.id()));
        while (!queue.isEmpty()) {
            Bomb bomb = queue.remove();
            if (!bomb.armed()) {
                continue;
            }
            bomb.disarm(world.now() + Explosion.DURATION_MILLIS);
            Set<Position> area = spread(bomb);
            world.explosions().add(new Explosion(world.newId(), bomb, area, world.now()));
            events.publish(new GameEvent.BombExploded(bomb.type(), bomb.position()));
            for (Bomb other : world.bombs().all()) {
                if (other.armed() && area.contains(other.position()) && queued.add(other.id())) {
                    queue.add(other);
                }
            }
        }
    }

    private Set<Position> spread(Bomb bomb) {
        Set<Position> area = new LinkedHashSet<>();
        area.add(bomb.position());
        for (Direction direction : Direction.values()) {
            Position p = bomb.position();
            for (int i = 0; i < bomb.range(); i++) {
                p = p.step(direction);
                if (!MapDefinition.inside(p)) {
                    break;
                }
                Block block = world.blocks().get(p);
                if (block != null) {
                    // Tile block (hancur ataupun tidak) tidak menjadi bagian area ledakan.
                    if (block.destroyedBy(bomb.type().piercing)) {
                        destroy(p, block);
                    }
                    break;
                }
                area.add(p);
            }
        }
        return area;
    }

    private void destroy(Position p, Block block) {
        world.blocks().remove(p);
        if (block == Block.DESTRUCTIBLE && world.random().nextDouble() < DROP_CHANCE) {
            PowerUpType[] types = PowerUpType.values();
            world.powerUps().put(p, types[world.random().nextInt(types.length)]);
        }
    }
}
