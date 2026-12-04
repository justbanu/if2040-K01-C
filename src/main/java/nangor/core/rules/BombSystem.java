package nangor.core.rules;

import java.util.List;
import nangor.core.bomb.Bomb;
import nangor.core.bomb.BombType;
import nangor.core.entity.Player;
import nangor.core.event.EventBus;
import nangor.core.event.GameEvent;
import nangor.core.map.Direction;
import nangor.core.map.Position;
import nangor.core.world.World;

/** F02 dan B02: pemasangan, fuse, detonasi remote, pelepasan slot, serta bomb yang ditendang. */
public final class BombSystem {
    private final World world;
    private final ExplosionSystem explosions;
    private final EventBus<GameEvent> events;
    private final boolean pvp;

    BombSystem(World world, ExplosionSystem explosions, EventBus<GameEvent> events, boolean pvp) {
        this.world = world;
        this.explosions = explosions;
        this.events = events;
        this.pvp = pvp;
    }

    void place(Player player) {
        // PvP: slot kembali tepat saat bomb meledak; mode lain menunggu api padam seperti semula.
        int used = pvp ? world.armedBombsOwned(player) : world.bombsOwned(player);
        if (used >= player.bombCapacity()) {
            world.announce("Kapasitas bomb penuh.");
            return;
        }
        Position tile = player.position();
        if (!world.walkable(tile) || world.bombAt(tile) != null || world.enemyAt(tile) != null) {
            world.announce("Tile tidak dapat ditempati bomb.");
            return;
        }
        Bomb bomb = player.selected().create(world.newId(), player, world.now());
        world.bombs().add(bomb);
        world.announce("Memasang " + bomb.type() + ". Segera menjauh!");
        events.publish(new GameEvent.BombPlaced(player.id(), bomb.type(), tile));
        // Bomb yang dipasang di dalam api langsung terpicu, termasuk Remote Bomb.
        igniteIfInFlames(bomb);
    }

    void detonateRemote(Player owner) {
        List<Bomb> remote = world.bombs().all().stream()
                .filter(b -> b.armed() && b.type() == BombType.REMOTE && b.ownerId() == owner.id())
                .toList();
        if (remote.isEmpty()) {
            world.announce("Tidak ada Remote Bomb aktif.");
        } else {
            explosions.detonate(remote);
        }
    }

    /** @return true bila bomb dapat ditendang ke arah tersebut */
    boolean kick(Bomb bomb, Direction direction, Player kicker) {
        Position next = bomb.position().step(direction);
        boolean hitsRival = hitsRival(bomb, next, kicker.id());
        if (!hitsRival && !world.bombCanEnter(next)) {
            return false;
        }
        events.publish(new GameEvent.BombKicked(bomb.position()));
        bomb.kick(direction, world.now(), kicker.id());
        world.announce("Bomb ditendang!");
        if (hitsRival) {
            explosions.detonate(List.of(bomb));
        }
        return true;
    }

    /** Aturan kick PvP: Normal Bomb yang meluncur ke tile pemain lain (bukan penendang) langsung meledak. */
    private boolean hitsRival(Bomb bomb, Position next, long kickerId) {
        Player target = world.playerAt(next);
        return pvp && bomb.type() == BombType.NORMAL && target != null && target.id() != kickerId;
    }

    void update() {
        world.explosions().removeIf(e -> !e.active(world.now()));
        world.bombs().removeIf(b -> b.releasable(world.now()));
        explosions.detonate(world.bombs().all().stream().filter(b -> b.armed() && b.due(world.now())).toList());
        world.bombs().all().stream().filter(b -> b.slideDue(world.now())).forEach(this::slide);
    }

    private void slide(Bomb bomb) {
        Position next = bomb.position().step(bomb.slideDirection());
        if (hitsRival(bomb, next, bomb.kickerId())) {
            explosions.detonate(List.of(bomb));
            return;
        }
        if (!world.bombCanEnter(next)) {
            bomb.stopSliding();
            return;
        }
        bomb.slideTo(next, world.now());
        igniteIfInFlames(bomb);
    }

    private void igniteIfInFlames(Bomb bomb) {
        if (world.inFlames(bomb.position())) {
            explosions.detonate(List.of(bomb));
        }
    }
}
