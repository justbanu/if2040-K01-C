package nangor.core.rules;

import nangor.core.bomb.Explosion;
import nangor.core.enemy.Enemy;
import nangor.core.entity.Player;
import nangor.core.event.EventBus;
import nangor.core.event.GameEvent;
import nangor.core.world.World;

/** Semua sumber damage: explosion, kontak, dan hazard enemy. */
public final class DamageSystem {
    private final World world;
    private final RespawnService respawn;
    private final PickupService pickups;
    private final EventBus<GameEvent> events;
    private final boolean pvp;

    DamageSystem(World world, RespawnService respawn, PickupService pickups, EventBus<GameEvent> events, boolean pvp) {
        this.world = world;
        this.respawn = respawn;
        this.pickups = pickups;
        this.events = events;
        this.pvp = pvp;
    }

    /** @return true bila player benar-benar kehilangan nyawa */
    public boolean hurt(Player player) {
        if (!player.loseLife(world.now())) {
            return false;
        }
        world.announce("Deeper terkena serangan. Nyawa: " + player.lives());
        events.publish(new GameEvent.PlayerDamaged(player.id(), player.lives()));
        if (player.alive() && pvp) {
            // PvP: tidak pindah ke spawn; langsung kebal di tile yang sama.
            player.respawnAt(player.position(), world.now());
        } else if (player.alive()) {
            // Bila tidak ada tile bebas sama sekali, player tetap di tempat dan tetap kebal.
            player.respawnAt(respawn.freeTile(player).orElse(player.position()), world.now());
            pickups.collectAt(player);
        }
        return true;
    }

    void apply() {
        for (Explosion explosion : world.explosions().all()) {
            if (explosion.active(world.now())) {
                burnPlayers(explosion);
                burnEnemies(explosion);
            }
        }
        world.enemies().all().forEach(Enemy::strike);
    }

    private void burnPlayers(Explosion explosion) {
        for (Player player : world.players()) {
            if (pvp && blockedByShield(explosion, player)) {
                continue;
            }
            if (explosion.covers(player.position()) && !explosion.hasDamaged(player.id()) && hurt(player)) {
                explosion.markDamaged(player.id());
            }
        }
    }

    /** PvP: perisai yang menahan ledakan memangkas cooldown sesuai jenis bomb (sekali per ledakan). */
    private boolean blockedByShield(Explosion explosion, Player player) {
        if (!player.alive() || !player.shielded(world.now()) || !explosion.covers(player.position())
                || explosion.hasDamaged(player.id())) {
            return false;
        }
        explosion.markDamaged(player.id());
        player.shortenShieldCooldown(world.now(), PvpRules.shieldReset(explosion.type()));
        world.announce("Perisai menahan " + explosion.type() + "! Cooldown dipangkas.");
        return true;
    }

    private void burnEnemies(Explosion explosion) {
        for (Enemy enemy : world.enemies().all()) {
            if (!explosion.covers(enemy.position()) || explosion.hasDamaged(enemy.id())
                    || !enemy.vulnerable(world.now())) {
                continue;
            }
            explosion.markDamaged(enemy.id());
            enemy.damage(explosion.type().damage);
            if (!enemy.alive()) {
                world.addScore(enemy.scoreValue());
                world.announce(enemy.name() + " dikalahkan! +" + enemy.scoreValue());
                events.publish(new GameEvent.EnemyDefeated(enemy.name(), enemy.scoreValue()));
            }
        }
    }
}
