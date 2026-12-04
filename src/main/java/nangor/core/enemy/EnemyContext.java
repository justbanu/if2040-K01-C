package nangor.core.enemy;

import nangor.core.entity.Player;
import nangor.core.map.Position;

/** Yang dibutuhkan enemy dari dunia permainan (Interface Segregation / Dependency Inversion). */
public interface EnemyContext {
    Player nearestPlayer(Position from);

    /** Player hidup pada tile tersebut, atau null. */
    Player playerAt(Position tile);

    boolean enemyCanEnter(Position tile, Enemy self);

    /** Langkah pertama menuju target lewat tile yang boleh dimasuki enemy. */
    Position pathStep(Position target, Enemy self);

    /** @return true bila player benar-benar kehilangan nyawa */
    boolean hurt(Player player);
}
