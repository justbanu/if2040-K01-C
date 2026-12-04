package nangor.core.bomb;

import nangor.core.entity.Player;

public final class PumpedBomb extends TimedBomb {
    public static final long FUSE_MILLIS = 4500;
    public static final int EXTRA_RANGE = 2;
    public static final int MAX_RANGE = 7;

    public PumpedBomb(long id, Player owner, long now) {
        super(id, owner, Math.min(MAX_RANGE, owner.blastRange() + EXTRA_RANGE), BombType.PUMPED, now, FUSE_MILLIS);
    }
}
