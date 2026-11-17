package nangor.core;

final class PumpedBomb extends Bomb {
    PumpedBomb(long id, Player player, long placedAt) {
        super(id, player, BombType.PUMPED,
                Math.min(7, player.blastRange + 2), placedAt);
    }
}


/*
super(...) memanggil constructor Bomb untuk mengisi data bom. player.blastRange + 2 menambah jangkauan dua kotak, dan Math.min(7, ...) 
membatasinya ke tujuh. Misalnya, jangkauan pemain 3 jadi 5, dan jangkauan 5 jadi 7. Fuse 4,5 detik dibaca dari BombType.PUMPED oleh due(now)
 yang diwarisi dari Bomb
*/