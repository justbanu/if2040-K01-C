package nangor.core.enemy;

import java.util.ArrayList;
import java.util.List;
import nangor.core.map.Direction;
import nangor.core.map.MapDefinition;
import nangor.core.map.Position;

/** Pola serangan Draco (F05.3.2). Tiap pola menentukan syarat, area, durasi, dan kerentanan sendiri. */
public enum AttackPattern {
    FIRE_BREATH {
        @Override boolean usable(Position boss, Position target, int phase) { return inLine(boss, target); }
        @Override List<Position> area(Draco boss, BossContext context, Position target, Direction facing) {
            return line(boss.position(), facing, MapDefinition.WIDTH, context::open);
        }
        @Override long duration(int phase) { return phase == 2 ? 500 : 1000; }
        @Override public boolean opensVulnerability() { return true; }
    },
    SWOOP {
        @Override boolean usable(Position boss, Position target, int phase) { return inLine(boss, target); }
        @Override List<Position> area(Draco boss, BossContext context, Position target, Direction facing) {
            return line(boss.position(), facing, boss.position().distance(target),
                    p -> context.open(p) && context.bossCanEnter(p, boss));
        }
        @Override long duration(int phase) { return phase == 2 ? 500 : 1000; }
        @Override public boolean opensVulnerability() { return true; }
        @Override boolean charges() { return true; }
    },
    BITE {
        @Override boolean usable(Position boss, Position target, int phase) {
            return inLine(boss, target) && boss.distance(target) <= reach(phase);
        }
        @Override List<Position> area(Draco boss, BossContext context, Position target, Direction facing) {
            return line(boss.position(), facing, reach(boss.phase()), context::open);
        }
        @Override long duration(int phase) { return 750; }
        private int reach(int phase) { return phase == 2 ? 2 : 1; }
    },
    WING_GUST {
        @Override boolean usable(Position boss, Position target, int phase) { return true; }
        @Override List<Position> area(Draco boss, BossContext context, Position target, Direction facing) {
            int radius = boss.phase() == 2 ? 2 : 1;
            List<Position> tiles = new ArrayList<>();
            for (int y = -radius; y <= radius; y++) {
                for (int x = -radius; x <= radius; x++) {
                    Position p = new Position(boss.position().x() + x, boss.position().y() + y);
                    if ((x != 0 || y != 0) && context.open(p)) {
                        tiles.add(p);
                    }
                }
            }
            return tiles;
        }
        @Override long duration(int phase) { return 1000; }
    };

    abstract boolean usable(Position boss, Position target, int phase);

    /** Tile yang diserang; untuk serangan garis urutannya dari tile terdekat. */
    abstract List<Position> area(Draco boss, BossContext context, Position target, Direction facing);

    abstract long duration(int phase);

    public boolean opensVulnerability() { return false; }

    /** Apakah boss bergerak menyusuri areanya saat serangan aktif. */
    boolean charges() { return false; }

    private static boolean inLine(Position boss, Position target) {
        return boss.alignedWith(target) && !boss.equals(target);
    }

    private static List<Position> line(Position origin, Direction facing, int length,
                                       java.util.function.Predicate<Position> passable) {
        List<Position> tiles = new ArrayList<>();
        Position p = origin;
        for (int i = 0; i < length; i++) {
            p = p.step(facing);
            if (!passable.test(p)) {
                break;
            }
            tiles.add(p);
        }
        return tiles;
    }
}
