package nangor.core.enemy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import nangor.core.map.Direction;
import nangor.core.map.Position;
import nangor.core.score.ScoreCalculator;

/** Boss Green Garden. Arena tidak memiliki gerbang: serangan aktif ketika player memasuki batasnya. */
public final class Draco extends Enemy {
    public static final int HEALTH = 8;

    private final BossContext context;
    private BossStage stage = new BossStage.Waiting();
    private AttackPattern lastPattern;
    private Direction facing = Direction.LEFT;

    public Draco(long id, Position spawn, BossContext context) {
        super(id, spawn, HEALTH, ScoreCalculator.BOSS);
        this.context = context;
    }

    @Override
    public void update(long now) {
        if (alive()) {
            stage.update(this, now);
        }
    }

    @Override
    public void strike() {
        if (alive()) {
            stage.strike(this);
        }
    }

    @Override public boolean vulnerable(long now) { return alive() && stage.vulnerable(now); }
    @Override public String name() { return "Draco"; }
    @Override public char symbol() { return 'B'; }
    @Override public String behavior() { return stageName(); }

    public int phase() { return health() <= maxHealth() / 2 ? 2 : 1; }
    public String stageName() { return alive() ? stage.name().name() : "DEFEATED"; }
    /** Pola terakhir yang dipilih, atau null bila belum menyerang. */
    public AttackPattern lastPattern() { return lastPattern; }
    public Direction facing() { return facing; }
    public Set<Position> warningTiles() { return alive() ? stage.warningTiles() : Set.of(); }
    public Set<Position> attackTiles() { return alive() ? stage.attackTiles() : Set.of(); }

    /** Pola yang boleh dipilih; pola sebelumnya dikecualikan selama masih ada pilihan lain. */
    List<AttackPattern> eligible(Position target) {
        List<AttackPattern> choices = new ArrayList<>(Arrays.stream(AttackPattern.values())
                .filter(a -> a.usable(position(), target, phase())).toList());
        if (choices.size() > 1) {
            choices.remove(lastPattern);
        }
        return choices;
    }

    void beginAttack(long now) {
        Position target = context.nearestPlayer(position()).position();
        List<AttackPattern> choices = eligible(target);
        AttackPattern pattern = choices.get(context.choose(choices.size()));
        lastPattern = pattern;
        facing = Direction.toward(position(), target);
        List<Position> path = pattern.area(this, context, target, facing);
        enter(new BossStage.Warning(
                new Attack(pattern, target, path, new LinkedHashSet<>(path), pattern.duration(phase())), now));
        context.warn(this, pattern);
    }

    void enter(BossStage next) { stage = next; }

    BossContext context() { return context; }
}
