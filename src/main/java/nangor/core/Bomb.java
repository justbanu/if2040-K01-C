    package nangor.core;

abstract class Bomb extends Entity {
    final long owner;
    final int range;
    final BombType type;
    private final long placedAt;

    boolean armed = true;
    long releaseAt = Long.MAX_VALUE;

    Bomb(long id, Player player, BombType type, int range, long placedAt) {
        super(id, player.position);
        this.owner = player.id;
        this.type = type;
        this.range = range;
        this.placedAt = placedAt;
    }

    boolean due(long now) {
        return armed && type.isFuseDue(placedAt, now);
    }
}


/*
- abstract class Bomb extends Entity berarti Bomb adalah kelas induk untuk jenis-jenis bom. Entity sudah punya ID dan posisi. 
super(id, player.position) mengisi keduanya dengan ID bom dan posisi pemain ketika memasang bom.
- owner, range, dan placedAt menyimpan ID pemilik, jangkauan, dan waktu pemasangan. Kalau pemain bergerak atau mengambil Fire Up 
setelah memasang bom, bom yang sudah terpasang tetap memakai posisi dan jangkauan awalnya.
- armed berarti bom masih bisa dipicu. releaseAt nanti diisi oleh engine saat bom meledak, supaya slot bom baru kembali setelah efek ledakannya selesai. 
Long.MAX_VALUE dipakai sebagai nilai awal sebelum waktu pelepasan ditentukan.
- due(now) menjawab apakah bom masih aktif dan fuse-nya sudah habis. Perhitungannya menggunakan isFuseDue yang lo buat di commit sebelumnya.
*/