package nangor.core.enemy;

import java.util.List;
import java.util.Set;
import nangor.core.map.Position;

/** Serangan yang arah dan targetnya sudah dikunci sejak warning dimulai. */
record Attack(AttackPattern pattern, Position target, List<Position> path, Set<Position> area, long duration) {
    Attack {
        path = List.copyOf(path);
        area = Set.copyOf(area);
    }
}
