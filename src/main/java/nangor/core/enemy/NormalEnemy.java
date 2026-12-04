package nangor.core.enemy;

import nangor.core.entity.Player;
import nangor.core.map.EnemySpec;
import nangor.core.map.Position;
import nangor.core.score.ScoreCalculator;

public final class NormalEnemy extends Enemy {
    public static final long MOVE_MILLIS = 700;

    private final MovementStrategy movement;
    private final EnemyContext context;
    private long nextMove = MOVE_MILLIS;

    public NormalEnemy(long id, EnemySpec spec, EnemyContext context) {
        super(id, spec.spawn(), 1, ScoreCalculator.NORMAL_ENEMY);
        MovementStrategy patrol = new PatrolStrategy(spec.route());
        this.movement = spec.chase() ? new ChaseStrategy(patrol) : patrol;
        this.context = context;
    }

    @Override
    public void update(long now) {
        if (!alive() || now < nextMove) {
            return;
        }
        nextMove = now + MOVE_MILLIS;
        Position next = movement.next(this, context);
        Player target = context.playerAt(next);
        if (target != null) {
            context.hurt(target);
        } else if (context.enemyCanEnter(next, this)) {
            moveTo(next);
        }
    }

    @Override public String name() { return "Enemy"; }
    @Override public char symbol() { return 'E'; }
    @Override public String behavior() { return movement.behavior(); }
}
