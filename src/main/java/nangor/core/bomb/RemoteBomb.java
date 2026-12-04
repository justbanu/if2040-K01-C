package nangor.core.bomb;

import nangor.core.entity.Player;

/** Hanya meledak lewat DETONATE atau chain reaction. */
public final class RemoteBomb extends Bomb {
    public RemoteBomb(long id, Player owner) {
        super(id, owner, owner.blastRange(), BombType.REMOTE);
    }

    @Override
    public boolean due(long now) { return false; }
}
