package nangor.core.rules;

import nangor.core.bomb.Bomb;
import nangor.core.bomb.BombType;
import nangor.core.entity.Player;
import nangor.core.map.Direction;
import nangor.core.map.Position;
import nangor.core.world.World;

/** Aksi yang diminta pemain (F01). Pemain yang sudah mati diabaikan. */
public final class PlayerActions {
    private final World world;
    private final BombSystem bombs;
    private final DamageSystem damage;
    private final PickupService pickups;
    /** Hanya di PvP pemain saling menghalangi; di co-op pemain boleh menempati tile yang sama. */
    private final boolean pvp;

    PlayerActions(World world, BombSystem bombs, DamageSystem damage, PickupService pickups, boolean pvp) {
        this.world = world;
        this.bombs = bombs;
        this.damage = damage;
        this.pickups = pickups;
        this.pvp = pvp;
    }

    public void move(Player player, Direction direction) {
        if (!player.alive() || !player.canMove(world.now())) {
            return;
        }
        player.face(direction);
        Position next = player.position().step(direction);
        if (!world.walkable(next) || pvp && world.playerAt(next) != null) {
            return;
        }
        Bomb obstacle = world.bombAt(next);
        if (obstacle != null) {
            // Bomb Kick selalu aktif.
            if (bombs.kick(obstacle, direction, player)) {
                player.startMoveCooldown(world.now());
            }
            return;
        }
        if (world.enemyAt(next) != null) {
            damage.hurt(player);
            return;
        }
        player.startMoveCooldown(world.now());
        player.moveTo(next);
        pickups.collectAt(player);
    }

    public void select(Player player, BombType type) {
        if (player.alive()) {
            world.announce(player.select(type) ? "Bomb terpilih: " + type : "Ambil r untuk membuka Remote Bomb.");
        }
    }

    public void placeBomb(Player player) {
        if (player.alive()) {
            bombs.place(player);
        }
    }

    public void detonate(Player player) {
        if (player.alive()) {
            bombs.detonateRemote(player);
        }
    }

    public void shield(Player player) {
        if (player.alive() && player.activateShield(world.now())) {
            world.announce("Perisai aktif 2 detik; cooldown " + player.shieldCooldownMillis() / 1000 + " detik.");
        }
    }
}
