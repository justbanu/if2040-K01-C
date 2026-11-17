package nangor.core;

final class RemoteBomb extends Bomb {
    RemoteBomb(long id, Player player, long placedAt) {
        super(id, player, BombType.REMOTE, player.blastRange, placedAt);
    }
}


/*
Remote memakai jangkauan pemain. Di BombType.REMOTE, fuse bernilai -1, jadi due(now) selalu false. 
Nanti engine yang memicunya saat pemilik memberi perintah detonasi atau saat bom kena ledakan lain
*/