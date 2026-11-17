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
}

/* commit 1
Polanya sama kayak PowerUpType, cuma sekarang tiap pilihan menyimpan dua nilai. 
Contohnya PUMPED('O', 2) berarti simbolnya O di terminal dan damage-nya 2 saat mengenai boss yang sedang rentan.
 Nanti NormalBomb, PumpedBomb, dan RemoteBomb yang menentukan kapan masing-masing bom meledak
*/


/* commit 2
Angka ketiga adalah durasi fuse dalam milidetik. Normal 3 detik, Pumped 4,5 detik. -1 menandai Remote yang tidak punya fuse otomatis.
placedAt adalah waktu bom dipasang dan now adalah waktu game saat ini. now - placedAt menghitung berapa lama bom sudah aktif.
Kalau Normal dipasang saat waktu game 1_000, di 3_999 hasilnya false karena baru lewat 2_999 ms. Di 4_000 hasilnya true karena sudah lewat tepat 3.000 ms.
isFuseDue cuma menjawab apakah fuse sudah habis. Engine nanti yang memicu ledakan, termasuk saat pemain mendetonasi Remote atau ketika bom terkena ledakan lain
*/