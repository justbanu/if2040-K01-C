package nangor.core.rules;

import nangor.core.entity.Player;
import nangor.core.event.EventBus;
import nangor.core.event.GameEvent;
import nangor.core.map.PowerUpType;
import nangor.core.world.World;

/** F06.3 dan B04: efek power-up berlaku untuk pemain yang mengambilnya. */
final class PickupService {
    private final World world;
    private final EventBus<GameEvent> events;

    PickupService(World world, EventBus<GameEvent> events) {
        this.world = world;
        this.events = events;
    }

    void collectAt(Player player) {
        PowerUpType power = world.powerUps().remove(player.position());
        if (power != null) {
            player.collect(power);
            world.announce("Power-up: " + power);
            events.publish(new GameEvent.PowerUpCollected(player.id(), power));
        }
    }
}
