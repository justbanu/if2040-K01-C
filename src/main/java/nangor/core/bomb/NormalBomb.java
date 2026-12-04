package nangor.core.bomb;

import nangor.core.entity.Player;

public final class NormalBomb extends TimedBomb {
    public static final long FUSE_MILLIS = 3000;

    public NormalBomb(long id, Player owner, long now) {
        super(id, owner, owner.blastRange(), BombType.NORMAL, now, FUSE_MILLIS);
    }
}
