package nangor.core;

/** Objek di dalam arena yang punya identitas dan posisi tile. */
public abstract class Entity {
    final long id;
    Position position;

    protected Entity(long id, Position position) {
        this.id = id;
        this.position = java.util.Objects.requireNonNull(position);
    }

    public long getId() { return id; }

    public Position getPosition() { return position; }
}
