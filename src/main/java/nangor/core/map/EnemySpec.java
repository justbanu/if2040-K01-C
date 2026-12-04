package nangor.core.map;

import java.util.List;

/** Konfigurasi satu Normal Enemy; rute dimulai pada titik spawn. */
public record EnemySpec(boolean chase, List<Position> route) {
    public EnemySpec {
        route = List.copyOf(route);
    }

    public Position spawn() {
        return route.get(0);
    }
}
