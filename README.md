# Nangor Blast

Nangor Blast adalah game Bomberman satu pemain yang dikembangkan dengan Java untuk
Tugas Besar IF2010 Pemrograman Berorientasi Objek. Pemain bergerak di arena 14 × 10
tile, memasang bom, menghancurkan blok, dan mengambil power-up. Targetnya
mengalahkan semua musuh, termasuk Draco, lalu mencapai pintu keluar sebelum waktu
habis. Arena yang dikerjakan adalah Green Garden (Map A).

## Kompilasi dan menjalankan program

Kebutuhan untuk build adalah JDK 17 atau lebih baru dan `make`. Pastikan
`java`, `javac`, dan `jar` tersedia di terminal. Jalankan perintah dari root
repo.

| Perintah | Fungsi |
| --- | --- |
| `make compile` | Mengompilasi source Java di `src/main/java` ke `build/classes` dengan target Java 17. |
| `make build` atau `make` | Mengompilasi dan membuat `build/nangor-blast.jar` beserta folder konfigurasi. |
| `make run` | Melakukan build lalu menjalankan JAR dengan kelas utama `nangor.Main`. |
| `make clean` | Menghapus folder hasil build. |

Untuk build dan menjalankan game setelah integrasi selesai:

```sh
make build
java -jar build/nangor-blast.jar
```

**Status build Milestone 1.** Kompilasi pada snapshot `integration` yang
ditinjau masih gagal di `Player.java`. Kelas utama `nangor.Main` juga belum
tersedia. Target build dan run di atas memakai nama kelas utama yang direncanakan.

## Pembagian tugas

| Anggota | Branch | Tanggung jawab |
| --- | --- | --- |
| Muhammad Rizqi Azhar | `feature/f00-f07-map` | Inisialisasi, konfigurasi, dan validasi map (F00, F07). |
| Natasha Aurellia | `feature/f01-f09-core` | Player, input, command, dan transisi state permainan (F01, F09 Core). |
| Banu Agil Triyanto | `feature/f02-f04-f06-combat` | Bom, ledakan, blok, dan power-up (F02, F03, F04, F06). |
| Muhammad Rizqi Azhar | `feature/f05-enemies-draco` | Musuh biasa, strategi gerak, dan boss Draco (F05). |
| Herlambang Setiaji Prabowo | `feature/f08-f09-ui` | Skor, HUD, tampilan terminal, integrasi, pengujian, dan dokumentasi (F08, F09 UI). |

Untuk Milestone 1, setiap anggota menyusun class diagram untuk bagian yang
menjadi tanggung jawabnya. Diagram tiap bagian menjadi bahan untuk dokumen
rancangan struktur objek kelompok.

## Status fitur Milestone 1

| Fitur | Status |
| --- | --- |
| F00 Inisialisasi | Kerangka model map sudah ada di branch Map. Loader, validasi, dan inisialisasi sesi masih dikerjakan. |
| F01 Player | Kelas Player dan logika dasar sudah masuk `integration`. Kompilasi dan uji dalam game masih menyusul. |
| F02 Bomb | Normal, Pumped, dan Remote Bomb serta aturan fuse sudah masuk `integration`. Pemasangan dan detonasi melalui engine masih menyusul. |
| F03 Explosion | Area, durasi, dan perhitungan jangkauan ledakan sudah masuk `integration`. Damage dan rantai ledakan dalam engine masih perlu disambungkan dan diuji. |
| F04 Block | Aturan blok yang dapat dihancurkan tiap jenis bom sudah masuk `integration`. Perubahan tile saat game berjalan masih perlu diuji. |
| F05 Enemy dan Draco | Kerangka `Enemy` masih di feature branch. Perilaku musuh biasa dan Draco masih dikerjakan. |
| F06 Power-Up | Jenis item dan peluang drop sudah masuk `integration`. Pengambilan dan penerapan efek masih perlu diintegrasikan dan diuji. |
| F07 Map | Layout Green Garden sudah ada di branch Enemy. Pemuatan, validasi, dan pemakaian map di game masih dikerjakan. |
| F08 Score | Implementasi sistem skor dijadwalkan untuk Milestone 2. |
| F09 Game Flow | Command, state, dan pemetaan input sudah masuk `integration`. Implementasi HUD dan tampilan terminal dijadwalkan untuk Milestone 2. Game loop dan alur permainan lengkap masih perlu diintegrasikan. |

## Struktur repo

- `src/` menyimpan source Java dan tes.
- `config/` menyimpan data dan konfigurasi arena.
- `doc/` menyimpan dokumentasi tugas besar.
