package nangor.core.bomb;

import nangor.core.entity.Entity;
import nangor.core.entity.Player;
import nangor.core.map.Direction;
import nangor.core.map.Position;

/**
 * Induk semua bomb. Bomb aktif (armed) menghalangi tile; setelah meledak slotnya masih tertahan
 * sampai explosion selesai.
 */
public abstract class Bomb extends Entity {
    public static final long SLIDE_MILLIS = 100;

    private final long ownerId;
    private final int range;
    private final BombType type;
    private boolean armed = true;
    private long releaseAt = Long.MAX_VALUE;
    private Direction sliding;
    private long nextSlide;
    private long kickerId;

    protected Bomb(long id, Player owner, int range, BombType type) {
        super(id, owner.position());
        this.ownerId = owner.id();
        this.range = range;
        this.type = type;
    }

    /** Apakah bomb harus meledak sendiri pada waktu {@code now}. */
    public abstract boolean due(long now);

    public long ownerId() { return ownerId; }
    public int range() { return range; }
    public BombType type() { return type; }
    public boolean armed() { return armed; }
    public boolean releasable(long now) { return !armed && now >= releaseAt; }

    public void disarm(long releaseTime) {
        armed = false;
        sliding = null;
        releaseAt = releaseTime;
    }

    public boolean sliding() { return sliding != null; }
    public Direction slideDirection() { return sliding; }

    public void kick(Direction direction, long now) {
        kick(direction, now, 0);
    }

    /** Mencatat penendang agar bomb tahu pemain mana yang boleh dilewati (aturan kick PvP). */
    public void kick(Direction direction, long now, long kicker) {
        kickerId = kicker;
        sliding = direction;
        nextSlide = now + SLIDE_MILLIS;
    }

    public long kickerId() { return kickerId; }

    public boolean slideDue(long now) { return armed && sliding != null && now >= nextSlide; }

    public void slideTo(Position next, long now) {
        moveTo(next);
        nextSlide = now + SLIDE_MILLIS;
    }

    public void stopSliding() { sliding = null; }
}
