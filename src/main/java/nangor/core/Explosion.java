package nangor.core;

import java.util.HashSet;
import java.util.Set;

final class Explosion extends Entity {
    final BombType type;
    final long owner;
    final int range;
    final Set<Position> tiles;
    final Set<Long> damaged = new HashSet<>();
    final long endAt;

    Explosion(long id, Bomb bomb, Set<Position> tiles, long now) {
        super(id, bomb.position);
        this.type = bomb.type;
        this.owner = bomb.owner;
        this.range = bomb.range;
        this.tiles = Set.copyOf(tiles);
        this.endAt = now + 500;
    }
}


/*
super(id, bomb.position) memberi ledakan ID sendiri dan menjadikan posisi bom saat meledak sebagai pusatnya. Nanti kalau Bomb Kick menggeser bom, pusat ledakannya ikut posisi baru.
type, owner, dan range diambil dari bom asal. type bisa dipakai engine untuk menentukan damage. range menyimpan jangkauan maksimum, sedangkan tiles berisi kotak yang benar-benar kena
 setelah memperhitungkan penghalang.
Set.copyOf(tiles) menyalin kotak hasil perhitungan engine. Kalau daftar asal berubah, area ledakan yang sudah dibuat tetap sama.
damaged mencatat ID target yang sudah menerima damage dari ledakan ini. Kalau engine mengecek target itu lagi pada putaran berikutnya, ID-nya sudah tercatat. 
Dua ledakan berbeda punya catatan masing-masing.
endAt = now + 500 berarti api berakhir 500 ms setelah ledakan dibuat. Kalau bom meledak pada 3_000, efeknya berakhir pada 3_500.

*/