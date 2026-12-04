package nangor.core.bomb;

import nangor.core.entity.Player;

/** Factory Method: setiap jenis membuat bomb dengan kebijakan sumbunya sendiri. */
public enum BombType {
    NORMAL('o', 1, false) {
        @Override public Bomb create(long id, Player owner, long now) { return new NormalBomb(id, owner, now); }
    },
    PUMPED('O', 2, true) {
        @Override public Bomb create(long id, Player owner, long now) { return new PumpedBomb(id, owner, now); }
    },
    REMOTE('@', 1, false) {
        @Override public Bomb create(long id, Player owner, long now) { return new RemoteBomb(id, owner); }
    };

    public final char symbol;
    public final int damage;
    public final boolean piercing;

    BombType(char symbol, int damage, boolean piercing) {
        this.symbol = symbol;
        this.damage = damage;
        this.piercing = piercing;
    }

    public abstract Bomb create(long id, Player owner, long now);
}
