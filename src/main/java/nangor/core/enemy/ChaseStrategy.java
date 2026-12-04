package nangor.core.enemy;

import nangor.core.map.Position;

/** CHASE bila player berada dalam jarak deteksi, selain itu kembali PATROL. */
public final class ChaseStrategy implements MovementStrategy {
    public static final int DETECTION_RANGE = 3;

    private final MovementStrategy patrol;
    private boolean chasing;

    public ChaseStrategy(MovementStrategy patrol) {
        this.patrol = patrol;
    }

    @Override
    public Position next(Enemy self, EnemyContext context) {
        Position target = context.nearestPlayer(self.position()).position();
        chasing = self.position().distance(target) <= DETECTION_RANGE;
        return chasing ? context.pathStep(target, self) : patrol.next(self, context);
    }

    @Override
    public String behavior() { return chasing ? "CHASE" : "PATROL"; }
}
