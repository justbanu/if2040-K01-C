package nangor.core.map;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/** Satu-satunya implementasi BFS: dipakai validasi map, pengejaran, dan respawn. */
public final class Pathfinder {
    private Pathfinder() { }

    /** Semua tile yang terhubung dari {@code start}. */
    public static Set<Position> reachable(Position start, Predicate<Position> passable) {
        Set<Position> seen = new LinkedHashSet<>();
        ArrayDeque<Position> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            Position current = queue.remove();
            for (Direction direction : Direction.values()) {
                Position next = current.step(direction);
                if (passable.test(next) && seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        return seen;
    }

    /** Tile terdekat (menurut langkah) dari {@code start} yang memenuhi {@code goal}. */
    public static Optional<Position> nearest(Position start, Predicate<Position> passable, Predicate<Position> goal) {
        return reachable(start, passable).stream().filter(goal).findFirst();
    }

    /** Langkah pertama pada jalur terpendek, atau {@code start} bila tidak ada jalur. */
    public static Position firstStep(Position start, Position target, Predicate<Position> passable) {
        if (start.equals(target)) {
            return start;
        }
        ArrayDeque<Position> queue = new ArrayDeque<>();
        Map<Position, Position> previous = new HashMap<>();
        queue.add(start);
        previous.put(start, start);
        while (!queue.isEmpty()) {
            Position current = queue.remove();
            for (Direction direction : Direction.values()) {
                Position next = current.step(direction);
                if (previous.containsKey(next) || !passable.test(next)) {
                    continue;
                }
                previous.put(next, current);
                if (next.equals(target)) {
                    while (!previous.get(next).equals(start)) {
                        next = previous.get(next);
                    }
                    return next;
                }
                queue.add(next);
            }
        }
        return start;
    }
}
