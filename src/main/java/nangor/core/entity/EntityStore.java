package nangor.core.entity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/** Koleksi entitas generik berurutan; iterasi memakai salinan sehingga aman dihapus saat chain reaction. */
public final class EntityStore<T extends Entity> {
    private final Map<Long, T> entries = new LinkedHashMap<>();

    public void add(T entity) {
        if (entries.putIfAbsent(entity.id(), entity) != null) {
            throw new IllegalArgumentException("ID entitas duplikat: " + entity.id());
        }
    }

    public List<T> all() { return List.copyOf(entries.values()); }

    public Optional<T> first(Predicate<? super T> predicate) {
        return entries.values().stream().filter(predicate).findFirst();
    }

    public void removeIf(Predicate<? super T> predicate) { entries.values().removeIf(predicate); }

    public int size() { return entries.size(); }
}
