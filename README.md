# Nangor Blast: Green Garden

<img src="assets/logo.png" alt="Logo Nangor Blast" width="480">

Permainan Bomberman berbasis Java untuk Tugas Besar IF2010 (Map A, Green Garden). Kalahkan lima Normal Enemy
dan Draco, lalu masuk pintu keluar sebelum 300 detik habis. Tersedia mode terminal dan GUI, untuk satu pemain
dua pemain co-op, atau dua pemain PvP di arena terpisah.

## Kebutuhan
- JDK 17 atau lebih baru
- Maven 3.9 (unduhan dependency pertama kali perlu internet)
- `make`
- Mode terminal: jendela minimal 80 kolom. Mode GUI: desktop grafis.
- Opsional: Python 3 untuk `make smoke` dan `make docs`

## Kompilasi dan menjalankan

| Perintah | Fungsi |
|---|---|
| `make build` | menghasilkan `target/nangor-blast.jar` (sudah berisi dependency) |
| `make test` | menjalankan seluruh tes JUnit |
| `make run` | mode terminal |
| `make gui` | mode GUI |
| `make pvp` | mode terminal, langsung memilih PvP |
| `make smoke` | uji keyboard nyata pada pseudo-terminal (macOS/Linux) |
| `make web` | menyiapkan `index.html` dan JAR di `web/` untuk edisi browser |
| `make docs` | membuat ulang PDF di `doc/`, lihat [doc/README.md](doc/README.md) |
| `make clean` | menghapus hasil build |

    java -jar target/nangor-blast.jar [--gui | --plain] [--coop | --pvp]
         [--map FILE | --random mudah|normal|sulit] [--mute]
         [--config DIR] [--scores FILE] [--seed NUMBER]

| Opsi | Arti |
|---|---|
| `--gui` | buka GUI Swing |
| `--plain` | terminal tanpa raw mode (input dari pipe, diakhiri Enter) |
| `--coop` | dua pemain (tidak dapat digabung dengan `--pvp`) |
| `--pvp` | dua pemain saling melawan di arena PvP |
| `--map FILE` | muat map buatan Map Maker |
| `--random LEVEL` | mulai dengan map acak |
| `--mute` | tanpa musik dan efek suara |
| `--config DIR` | muat `green-garden.map` dan `green-garden.properties` dari folder lain |
| `--scores FILE` | lokasi file high score (bawaan `config/highscores.txt`) |
| `--seed NUMBER` | mengulang urutan acak (drop, Draco, map acak) |

## Panduan demo

### Semua mode
| Yang ditunjukkan | Cara |
|---|---|
| Terminal satu pemain | `make run`, lalu `1` |
| Terminal co-op | `make run`, tekan `C`, lalu `1` |
| GUI satu pemain | `make gui`, "Mulai Permainan", "Mulai permainan" |
| GUI co-op | centang "Dua pemain (co-op)" sebelum mulai |
| Terminal PvP | `make pvp` lalu `1`, atau `make run`, tekan `V`, lalu `1` |
| GUI PvP | centang "PvP 2 pemain" sebelum mulai |
| Pause, restart, menu | `P` saat bermain; di terminal lalu `P`, `R`, `M`, atau `Q`; di GUI pakai panel jeda |
| Petunjuk dan input invalid | di menu terminal tekan `2`; tekan tombol sembarang seperti `x` |
| Map tidak valid | `java -jar target/nangor-blast.jar --map config/green-garden.properties` (pesan galat, exit code 1) |
| Log dan nama thread | `java -Dorg.slf4j.simpleLogger.defaultLogLevel=debug -jar target/nangor-blast.jar --gui` |

### Semua bonus
| Bonus | Cara menunjukkan |
|---|---|
| B01 GUI (MVC) | `make gui` |
| B02 Bomb Kick | pasang bomb, menjauh satu tile, lalu bergerak ke arah bomb (selalu aktif, tidak bisa dimatikan) |
| B03 Map Maker | GUI, "Map Maker": pilih tile, klik arena, "Urungkan", "Validasi", "Simpan map", "Muat map", "Pakai map" |
| B03 map acak | di Map Maker pilih kesulitan lalu "Map acak"; di terminal tekan `G` di menu; atau `--random sulit` |
| B04 Co-op | dua pemain pada satu keyboard (GUI disarankan karena mendukung tombol ditahan bersamaan) |
| Kreativitas: PvP | `make pvp`; lihat [Mode PvP](#mode-pvp) untuk aturan yang bisa didemokan |
| B05 Design pattern | lihat tabel di bawah |
| Kreativitas: perisai | `V`/`C` (terminal) atau `Shift`/`Ctrl` (GUI) |
| Kreativitas: suara | musik latar `assets/bgm.wav` berulang dan efek suara; `S` di menu terminal atau `M` di GUI untuk mute |
| Kreativitas: high score | mainkan sampai WIN atau LOSE; skor tampil di menu |
| Kreativitas: web | `make web`, lalu `npx http-server web` dan buka alamat yang dicetak |

## Kontrol
| Aksi | Pemain 1 | Pemain 2 (co-op dan PvP) |
|---|---|---|
| Gerak | WASD (di terminal saat sendirian juga panah) | panah |
| Pasang bomb | Spasi | Enter |
| Jenis bomb | 1, 2 atau E, 3 | J, K, L |
| Detonasi remote | Q | / |
| Perisai | V (terminal), Shift (GUI) | C (terminal), Ctrl (GUI) |
| Jeda | P (GUI juga Escape) | |
| Suara | S di menu terminal, M saat bermain di GUI | |

Menu terminal: `1` mulai, `2` cara bermain, `3` keluar, `C` co-op, `V` PvP, `G` ganti map
(asli, mudah, normal, sulit), `S` suara. Co-op dan PvP tidak bisa aktif bersamaan; memilih satu mematikan yang
lain (begitu juga checkbox di GUI).

## Gameplay singkat
- Awal: 3 nyawa (maks 5), 1 bomb (maks 3), jangkauan 1 (maks 5). Setelah kena damage: respawn di tile kosong
  terdekat dari titik awal dan kebal 1,5 detik.
- Bomb: Normal (fuse 3 s), Pumped (4,5 s, jangkauan +2, damage boss 2, menghancurkan `R`), Remote (tanpa fuse,
  perlu `r`). Ledakan 0,5 s ke empat arah, dengan chain reaction.
- Block: `#` permanen, `D` rapuh (30% menjatuhkan power-up), `R` hanya hancur oleh Pumped.
- Power-up: `+` kapasitas, `f` jangkauan, `s` kecepatan, `r` remote, `h` nyawa. Efek berlaku hanya untuk
  pemain yang mengambilnya.
- Jenis power-up yang muncul hanya yang masih berguna (`PowerUpPool`): Bomb Up, Fire Up, dan Speed Up tidak
  muncul lagi bila sudah maksimal untuk semua pemain yang hidup; Remote paling banyak satu per ronde (Remote
  bawaan map ikut dihitung) dan hanya bila masih ada pemain yang belum memilikinya; Heart selalu bisa muncul.
  Pada akhirnya hanya Heart yang muncul. Restart mengembalikan semua peluang.
- Enemy: patrol dan chase (deteksi jarak 3). Draco: 8 HP, fase 2 saat HP <= 4, serangan Fire Breath, Bite,
  Swoop, Wing Gust; peringatan 1 s, cooldown 5 s, rentan 4 s setelah Fire Breath atau Swoop.
- Skor: 100 per enemy, 500 Draco; saat WIN ditambah 100 per nyawa dan 10 per detik tersisa.
- Legenda: `P` pemain (`p` saat kebal), `2` pemain kedua, `E` enemy, `B` Draco, `X` keluar, `o O @` bomb,
  `*` ledakan, `!` peringatan, `^` serangan.

## Mode PvP
Dua pemain saling melawan di `config/pvp-arena.map` (14 x 10, tanpa enemy, Draco, maupun exit). P1 mulai di
(1,1) dan P2 di (12,8), dihitung dari 0. Kontrol sama dengan co-op. Semua angka ada di `PvpRules`.
Mode PvP memakai arena bawaan JAR. `--config` dan Map Maker berlaku untuk map kampanye.

| Aturan | Isi |
|---|---|
| Menang | pemain terakhir yang masih punya nyawa; keduanya habis bersamaan atau waktu habis berarti seri |
| Damage | tidak respawn; tetap di tile yang sama dan kebal 1,5 s |
| Bomb | kapasitas awal dan maksimum 3; slot kembali tepat saat bomb meledak, termasuk bomb yang ditendang |
| Perisai | cooldown 18 s. Bila menahan ledakan, cooldown menjadi paling lama 3 s (Normal), 1 s (Pumped), atau 0 (Remote) |
| Power-up | muncul acak tiap 5-8 s di lantai kosong (bukan block, bomb, power-up, atau tile pemain), paling banyak 3. Bomb Up tidak pernah muncul karena kapasitas sudah maksimal; jenis lain mengikuti aturan power-up di atas |
| Bomb Kick | selalu aktif. Normal Bomb yang ditendang langsung meledak saat mencapai lawan; Pumped dan Remote berhenti seperti biasa |
| Tabrakan | pemain saling menghalangi seperti tembok, tanpa damage |

Map PvP divalidasi tersendiri (`MapLoader.parsePvp`): hanya `#`, `.`, dan tepat dua `P` yang saling
terjangkau. Validator map kampanye tidak berubah. Skor PvP tidak masuk high score.

## Bonus
| Bonus | Isi |
|---|---|
| B01 GUI | intro, menu, HUD, sprite, partikel; `GameController` (controller), `GameWindow`/`SwingRenderer` (view), `GameEngine` (model) |
| B02 Bomb Kick | selalu aktif; bomb meluncur 100 ms per tile sampai terhalang block, bomb, enemy, atau pemain; fuse tetap |
| B03 Map Maker | edit, urungkan (100 langkah), validasi, simpan/muat atomik, pakai, map acak 3 tingkat |
| B04 Local Multiplayer | nyawa dan bomb personal; power-up hanya untuk pengambil; skor dan timer bersama; pemain boleh menempati tile yang sama; LOSE bila keduanya habis nyawa |
| B05 Design Pattern | lima pola: Strategy, Factory Method, Command, State, Observer; Memento sebagai tambahan |
| Kreativitas | mode PvP, perisai (2 s, cooldown 12 s; 18 s di PvP), map acak, efek suara sintesis tanpa berkas aset, lima skor terbaik, edisi browser |

## Arsitektur paket

    nangor
    ├── Main                 membaca opsi dan merakit objek
    ├── core                 GameEngine (fasad), GameState, GameCommand, GameSnapshot
    │   ├── map              posisi, block, definisi dan validasi map, BFS
    │   │   └── generator    map acak dan tingkat kesulitan
    │   ├── entity           Entity, EntityStore<T>, Player
    │   ├── bomb             Bomb dan turunannya, Explosion
    │   ├── enemy            Enemy, strategi gerak, Draco dan tahapannya
    │   ├── world            keadaan satu sesi
    │   ├── rules            bomb, ledakan, damage, respawn, aksi pemain, menang/kalah, aturan PvP
    │   ├── event            EventBus<E>, GameEvent, EventLogger
    │   └── score            perhitungan dan penyimpanan skor
    ├── runtime              thread, antrean input, pemetaan tombol, high score, pilihan map
    ├── terminal             JLine dan tampilan teks
    ├── gui                  Swing, termasuk Map Maker
    └── audio                musik latar dan efek suara (javax.sound)

Arah ketergantungan: `terminal`, `gui`, `audio`, dan `runtime` memakai `core`; `core` tidak mengenal mereka.
Class diagram: [doc/class-diagram.pdf](doc/class-diagram.pdf).

## Proses paralel (F09.3)
| Thread | Tugas |
|---|---|
| `input-reader` | membaca keyboard ke antrean (terminal) |
| `player-action` (terminal) / EDT (GUI) | mengeksekusi perintah pemain |
| `enemy-loop` | enemy dan Draco |
| `bomb-map-loop` | waktu, fuse, ledakan, damage |
| `renderer` (terminal) / EDT (GUI) | menggambar snapshot immutable |
| `score-io` | menyimpan high score |
| `audio` | memutar efek suara |

State dilindungi satu `ReentrantLock` pada `GameEngine`, sehingga tidak ada urutan lock yang bisa deadlock.
Pendengar event dipanggil saat lock dipegang; pekerjaan lambat dipindah ke `score-io` dan `audio`. Pause
membekukan semua timer.

## Konsep OOP
| Konsep | Contoh |
|---|---|
| Inheritance | `Entity` > `Bomb` > `TimedBomb` > `NormalBomb`; `Entity` > `Enemy` > `Draco` |
| Abstract class / interface | `Enemy`, `Bomb`, `MovementStrategy`, `BossContext`, `Renderer`, `AudioSink` |
| Polymorphism | `Enemy.update/strike/vulnerable`, `Bomb.due`, `AttackPattern.area` |
| Generics | `EntityStore<T extends Entity>`, `EventBus<E>`, `CommandQueue<T>` |
| Exceptions | `MapValidationException`; kegagalan perangkat suara ditangani tanpa menghentikan game |
| Collections | `EntityStore`, peta block dan power-up, antrean BFS dan chain reaction |
| Concurrency | thread `LoopGroup`, `ReentrantLock`, `BlockingQueue`, snapshot immutable, `CopyOnWriteArrayList` |

## Design pattern
| Pola | Lokasi | Alasan |
|---|---|---|
| Strategy | `MovementStrategy`, `PatrolStrategy`, `ChaseStrategy` | perilaku gerak dapat diganti |
| Factory Method | `BombType.create` | tiap jenis membuat subclass bomb sendiri |
| Command | `GameCommand` | input terminal dan GUI memakai aksi yang sama |
| State | `GameState`, `BossStage` | transisi menu dan fase boss diputuskan state-nya |
| Observer | `EventBus`, `GameEvent` dengan `EventLogger`, `HighScoreRecorder`, `SoundPlayer` | aturan game tidak mengenal log, skor, atau suara |
| Memento | `MapDraft.Memento` | urungkan pada Map Maker |

## SOLID
- SRP: tiap class di `rules` menangani satu aturan.
- OCP: enemy atau pendengar event baru cukup menambah class.
- LSP: semua bomb dipakai lewat kontrak `due(now)`; Remote selalu `false`.
- ISP dan DIP: enemy hanya bergantung pada `EnemyContext` / `BossContext`; engine menerima `NanoClock`;
  suara menulis ke `AudioSink`.

## Pembagian tugas
Mengikuti pembagian pada README repo kelompok saat Milestone 1.

| Anggota | Fitur | Tanggung jawab |
|---|---|---|
| Muhammad Rizqi Azhar | F00, F05, F07 | inisialisasi, validasi map, enemy, Draco, Green Garden |
| Natasha Aurellia | F01, F09 core | player, input, command, transisi state |
| Banu Agil Triyanto | F02, F03, F04, F06 | bomb, ledakan, block, power-up |
| Herlambang Setiaji Prabowo | F08, F09 UI | skor, HUD, tampilan, integrasi, pengujian, dokumentasi |

## Status fitur
| Fitur | Status |
|---|---|
| F00 inisialisasi dan validasi, F07 map | berjalan |
| F01 player | berjalan |
| F02 bomb, F03 ledakan, F04 block, F06 power-up | berjalan |
| F05 enemy dan Draco | berjalan |
| F08 skor | berjalan |
| F09 game flow | berjalan |
| B01 sampai B05, kreativitas | diimplementasikan |

## Pengujian
`make test`: aturan player dan bomb, Draco, validasi map, skor, alur game, bonus, aturan PvP, thread paralel, terminal,
GUI tanpa layar, efek suara dengan perangkat tiruan, map acak (200 seed per tingkat), dan satu campaign sampai
menang.

- **macOS.** Pemulihan mode terminal dan tombol kontrol setelah keluar sudah teruji. Setelah build ulang,
  `make smoke` gagal pada pemeriksaan waktu karena tampilan pertama setelah restart menunjukkan `299s`,
  sementara tes mengharapkan `300s`.
- **Linux.** JUnit lulus dan arena PvP tampil dengan `--plain`. Uji pseudo-terminal `make smoke` gagal saat
  keluar dari game (`Game did not exit`).
- Hasil uji terminal di WSL dan Windows serta uji edisi web di browser belum tercatat.

Lihat [catatan pengujian](doc/testing.md) untuk rinciannya.

## CI dan web
- `.github/workflows/ci.yml`: build dan tes pada setiap pull request dan push selain `main`.
- `.github/workflows/pages.yml`: pada push ke `main`, build, tes, lalu publikasi edisi browser ke GitHub Pages.
  Aktifkan dulu Settings, Pages, Source: "GitHub Actions". Edisi web memuat CheerpJ dari CDN.

## Interpretasi untuk hal yang tidak dirinci spesifikasi
- Arena Draco pada map asli: kolom 8-13, baris 7-9 (hitungan dari 1). Draco mulai menyerang saat pemain
  pertama masuk arena; tidak ada gerbang.
- Pemain bergerak satu tile per 300 ms, enemy per 700 ms.
- Wing Gust dapat dipilih dari posisi mana pun; serangan lain butuh pemain sejajar.
- Bila waktu atau nyawa habis bersamaan dengan syarat menang, hasilnya LOSE.
- Map buatan dan acak: enemy bergantian chase dan patrol, arena Draco radius dua tile.
- PvP: hasil seri memakai layar LOSE dengan pesan "Seri.". Normal Bomb yang ditendang meledak di tile tepat
  sebelum lawan; jangkauan minimal 1 sehingga lawan tetap terkena.
- PvP: Remote bisa muncul sekali per ronde, jadi hanya satu pemain yang bisa membuka Remote Bomb.
- Stat dihitung per pemain hidup: pada PvP, Fire Up atau Speed Up baru berhenti muncul setelah kedua pemain
  masing-masing mencapai batas.

## Keterbatasan
- Kecepatan pseudo-terminal berada di luar cakupan pemulihan atribut JLine. Di macOS, `stty` dapat menampilkan
  `0 baud` setelah keluar.
- Validasi map kampanye mencakup keterjangkauan. Kemungkinan menang dalam 300 detik berada di luar cakupan validasi.
- Pesan status di bagian bawah GUI tampil dalam satu baris dan dapat terpotong jika terlalu panjang.
- Saat dua pemain memakai satu keyboard, beberapa kombinasi tombol yang ditekan bersamaan dapat tidak terbaca
  karena ghosting.
