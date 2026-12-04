package nangor.core.entity;

import java.util.Objects;
import nangor.core.map.Position;

/** Induk semua objek yang memiliki identitas dan posisi pada grid. */
public abstract class Entity {
    private final long id;
    private Position position;

    protected Entity(long id, Position position) {
        this.id = id;
        this.position = Objects.requireNonNull(position);
    }

    public final long id() { return id; }
    public final Position position() { return position; }

    public final void moveTo(Position next) {
        position = Objects.requireNonNull(next);
    }
}
