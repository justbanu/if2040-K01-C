package nangor.core.enemy;

import nangor.core.map.Position;

/** Strategy: menentukan tile berikutnya bagi sebuah Normal Enemy. */
public interface MovementStrategy {
    Position next(Enemy self, EnemyContext context);

    default String behavior() { return "PATROL"; }
}
