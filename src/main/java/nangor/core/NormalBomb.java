package nangor.core;

final class NormalBomb extends Bomb {
    NormalBomb(long id, Player player, long placedAt) {
        super(id, player, BombType.NORMAL, player.blastRange, placedAt);
    }
}



/*

NormalBomb menetapkan jenisnya ke NORMAL dan menyalin jangkauan pemain saat dipasang. 
Aturan tiga detik sudah ada di BombType.NORMAL. Misalnya, kalau dipasang pada 1_000 ms, due(3_999) masih false dan due(4_000) sudah true
due memberi jawaban ke engine, lalu engine yang memicu ledakan
*/