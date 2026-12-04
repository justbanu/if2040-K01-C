package nangor.core.rules;

import java.util.List;
import nangor.core.enemy.AttackPattern;
import nangor.core.enemy.BossContext;
import nangor.core.enemy.Enemy;
import nangor.core.entity.Player;
import nangor.core.event.EventBus;
import nangor.core.event.GameEvent;
import nangor.core.map.Pathfinder;
import nangor.core.map.Position;
import nangor.core.world.World;

/** Adaptasi dunia permainan ke antarmuka sempit yang dilihat enemy. */
final class EnemyEnvironment implements BossContext {
    private final World world;
    private final DamageSystem damage;
    private final EventBus<GameEvent> events;

    EnemyEnvironment(World world, DamageSystem damage, EventBus<GameEvent> events) {
        this.world = world;
        this.damage = damage;
        this.events = events;
    }

    @Override public Player nearestPlayer(Position from) { return world.nearestPlayer(from); }
    @Override public Player playerAt(Position tile) { return world.playerAt(tile); }
    @Override public boolean enemyCanEnter(Position tile, Enemy self) { return world.enemyCanEnter(tile, self); }

    @Override public Position pathStep(Position target, Enemy self) {
        return Pathfinder.firstStep(self.position(), target, p -> world.enemyCanEnter(p, self));
    }

    @Override public boolean hurt(Player player) { return damage.hurt(player); }
    @Override public List<Player> players() { return world.players(); }
    @Override public boolean inArena(Position tile) { return world.map().arena().contains(tile); }
    @Override public boolean open(Position tile) { return world.walkable(tile); }

    @Override public boolean bossCanEnter(Position tile, Enemy self) {
        return inArena(tile) && world.enemyCanEnter(tile, self);
    }

    @Override public int choose(int bound) { return world.random().nextInt(bound); }

    @Override public void warn(Enemy boss, AttackPattern pattern) {
        world.announce(boss.name() + ": " + pattern + "! Hindari tile !");
        events.publish(new GameEvent.BossWarned(boss.name(), pattern));
    }
}
