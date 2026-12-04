package nangor.core.rules;

import nangor.core.entity.Player;
import nangor.core.event.EventBus;
import nangor.core.event.GameEvent;
import nangor.core.map.PowerUpType;
import nangor.core.world.World;

/** F06.3: power-up diperoleh ketika player memasuki tilenya. Pada co-op efeknya dibagi ke kedua pemain. */
final class PickupService {
    private final World world;
    private final EventBus<GameEvent> events;
    private final boolean shared;

    PickupService(World world, EventBus<GameEvent> events, boolean shared) {
        this.world = world;
        this.events = events;
        this.shared = shared;
    }

    void collectAt(Player player) {
        PowerUpType power = world.powerUps().remove(player.position());
        if (power != null) {
            if (shared) {
                // Pemain yang sudah habis nyawa tidak ikut menerima, agar Heart tidak menghidupkannya kembali.
                world.players().stream().filter(Player::alive).forEach(p -> p.collect(power));
            } else {
                player.collect(power);
            }
            world.announce("Power-up: " + power + (shared ? " (untuk kedua pemain)" : ""));
            events.publish(new GameEvent.PowerUpCollected(player.id(), power));
        }
    }
}
