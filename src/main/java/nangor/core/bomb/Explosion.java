package nangor.core.bomb;

import java.util.HashSet;
import java.util.Set;
import nangor.core.entity.Entity;
import nangor.core.map.Position;

/** Satu aktivasi ledakan. Mencatat siapa yang sudah terkena agar damage hanya sekali. */
public final class Explosion extends Entity {
    public static final long DURATION_MILLIS = 500;

    private final Bomb source;
    private final Set<Position> tiles;
    private final Set<Long> damaged = new HashSet<>();
    private final long endAt;

    public Explosion(long id, Bomb source, Set<Position> tiles, long now) {
        super(id, source.position());
        this.source = source;
        this.tiles = Set.copyOf(tiles);
        this.endAt = now + DURATION_MILLIS;
    }

    public Set<Position> tiles() { return tiles; }
    public BombType type() { return source.type(); }
    public int blastRange() { return source.range(); }
    public long ownerId() { return source.ownerId(); }
    public boolean active(long now) { return now < endAt; }
    public boolean covers(Position p) { return tiles.contains(p); }
    public boolean hasDamaged(long entityId) { return damaged.contains(entityId); }
    public void markDamaged(long entityId) { damaged.add(entityId); }
}
