package nangor.core;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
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
    record Spread(Set<Position> tiles, List<Position> destroyedBlocks) {}
    static Spread calculateSpread(Bomb bomb, Map<Position, Block> blocks, Predicate<Position> insideMap) {
    Set<Position> tiles = new HashSet<>();
    List<Position> destroyedBlocks = new ArrayList<>();
    tiles.add(bomb.position);

    for (Direction direction : Direction.values()) {
        Position tile = bomb.position;

        for (int step = 0; step < bomb.range; step++) {
            tile = tile.step(direction);
            if (!insideMap.test(tile)) break;

            Block block = blocks.get(tile);
            if (block != null) {
                if (block.destroyedBy(bomb.type)) {
                    destroyedBlocks.add(tile);
                }
                break;
            }

            tiles.add(tile);
        }
    }

    return new Spread(Set.copyOf(tiles), List.copyOf(destroyedBlocks));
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