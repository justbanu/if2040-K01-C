package nangor.core.enemy;

import java.util.List;
import nangor.core.entity.Player;
import nangor.core.map.Position;

/** Kebutuhan tambahan boss di luar enemy biasa. */
public interface BossContext extends EnemyContext {
    List<Player> players();

    boolean inArena(Position tile);

    /** Tile di dalam map yang tidak ditempati block. */
    boolean open(Position tile);

    boolean bossCanEnter(Position tile, Enemy self);

    /** Bilangan acak pada [0, bound). */
    int choose(int bound);

    void warn(Enemy boss, AttackPattern pattern);
}
