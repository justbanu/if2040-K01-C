package nangor.core.enemy;

import java.util.List;
import nangor.core.map.Position;

/** Mengikuti rute tetap bolak-balik; kembali ke rute lewat jalur terpendek bila keluar darinya. */
public final class PatrolStrategy implements MovementStrategy {
    private final List<Position> route;
    private int index;
    private int step = 1;

    public PatrolStrategy(List<Position> route) {
        if (route.size() < 2) {
            throw new IllegalArgumentException("Rute patrol minimal 2 tile");
        }
        this.route = List.copyOf(route);
    }

    @Override
    public Position next(Enemy self, EnemyContext context) {
        if (self.position().equals(route.get(index))) {
            if (index == route.size() - 1) {
                step = -1;
            }
            if (index == 0) {
                step = 1;
            }
            index += step;
        }
        return context.pathStep(route.get(index), self);
    }
}
