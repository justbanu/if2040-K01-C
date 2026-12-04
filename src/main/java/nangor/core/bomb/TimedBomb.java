package nangor.core.bomb;

import nangor.core.entity.Player;

/** Bomb dengan sumbu waktu. */
public abstract class TimedBomb extends Bomb {
    private final long explodeAt;

    protected TimedBomb(long id, Player owner, int range, BombType type, long now, long fuseMillis) {
        super(id, owner, range, type);
        this.explodeAt = now + fuseMillis;
    }

    @Override
    public final boolean due(long now) { return now >= explodeAt; }
}
