package nangor.core;

public enum BombType {
    NORMAL('o', 1, 3_000),
    PUMPED('O', 2, 4_500),
    REMOTE('@', 1, -1);

    public final char symbol;
    public final int damage;
    private final long fuseMillis;

    BombType(char symbol, int damage, long fuseMillis) {
        this.symbol = symbol;
        this.damage = damage;
        this.fuseMillis = fuseMillis;
    }

    boolean isFuseDue(long placedAt, long now) {
        return fuseMillis >= 0 && now - placedAt >= fuseMillis;
    }
    Bomb create(long id, Player player, long now) {
    return switch (this) {
        case NORMAL -> new NormalBomb(id, player, now);
        case PUMPED -> new PumpedBomb(id, player, now);
        case REMOTE -> new RemoteBomb(id, player, now);
    };
}
}

/* commit 1
Polanya sama kayak PowerUpType, cuma sekarang tiap pilihan menyimpan dua nilai. 
Contohnya PUMPED('O', 2) berarti simbolnya O di terminal dan damage-nya 2 saat mengenai boss yang sedang rentan.
 Nanti NormalBomb, PumpedBomb, dan RemoteBomb yang menentukan kapan masing-masing bom meledak
*/


/* commit 2
Polanya sama kayak PowerUpType, cuma sekarang tiap pilihan menyimpan dua nilai. 
Contohnya PUMPED('O', 2) berarti simbolnya O di terminal dan damage-nya 2 saat mengenai boss yang sedang rentan.
Nanti NormalBomb, PumpedBomb, dan RemoteBomb yang menentukan kapan masing-masing bom meledak
*/