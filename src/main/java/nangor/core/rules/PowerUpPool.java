package nangor.core.rules;

import java.util.Arrays;
import java.util.List;
import nangor.core.entity.Player;
import nangor.core.map.PowerUpType;
import nangor.core.world.World;

/**
 * Memilih jenis power-up yang masih berguna pada ronde ini, untuk drop dari block maupun spawn PvP.
 * <ul>
 *   <li>Bomb Up, Fire Up, Speed Up: peluang 0 bila statnya sudah maksimal untuk semua pemain yang hidup
 *       (single-player: satu pemain; co-op: efeknya dibagi; PvP: kedua pemain masing-masing).</li>
 *   <li>Remote: paling banyak muncul sekali per ronde (Remote jaminan pada map ikut dihitung), dan hanya bila
 *       masih ada pemain hidup yang belum memilikinya.</li>
 *   <li>Heart: selalu mungkin, sehingga pada akhirnya hanya Heart yang muncul.</li>
 * </ul>
 * Stat tidak pernah turun dalam satu ronde, jadi jenis yang sudah tertutup tetap tertutup sampai restart.
 */
final class PowerUpPool {
    private final World world;
    private boolean remoteAppeared;

    PowerUpPool(World world) {
        this.world = world;
        remoteAppeared = world.powerUps().containsValue(PowerUpType.REMOTE);
    }

    PowerUpType pick() {
        List<PowerUpType> eligible = Arrays.stream(PowerUpType.values()).filter(this::eligible).toList();
        PowerUpType type = eligible.get(world.random().nextInt(eligible.size()));
        if (type == PowerUpType.REMOTE) {
            remoteAppeared = true;
        }
        return type;
    }

    private boolean eligible(PowerUpType type) {
        return switch (type) {
            case REMOTE -> !remoteAppeared && usefulToSomeone(type);
            case HEART -> true;
            default -> usefulToSomeone(type);
        };
    }

    private boolean usefulToSomeone(PowerUpType type) {
        return world.players().stream().filter(Player::alive).anyMatch(p -> !p.maxed(type));
    }
}
