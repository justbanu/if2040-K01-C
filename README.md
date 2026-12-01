# Nangor Blast (IF2010 - Kelompok K01-C, map Green Garden)

Permainan Bomberman berbasis CLI dengan GUI Swing sebagai bonus. Kendalikan Deeper di **Green Garden**: kalahkan 5 Normal Enemy
dan boss **Draco**, lalu capai portal keluar sebelum waktu 300 detik habis.

![menu](doc/screenshots/1_menu.png)
![game](doc/screenshots/5_boss_warning.png)

## Kebutuhan
- JDK 17+ dan Maven 3.8+ (`mvn`); `make` opsional (di Windows jalankan perintah `mvn` di bawah secara langsung).
- Mode terminal: terminal yang mendukung ANSI (Windows Terminal, PowerShell 7, macOS/Linux). Mode GUI tidak butuh terminal khusus.

## Build dan Menjalankan
```bash
make build        # atau: mvn -q -DskipTests package
make run          # terminal   (java -jar target/nangor-blast.jar)
make run-gui      # GUI Swing  (java -jar target/nangor-blast.jar --gui)
make map-maker    # Map Maker langsung
make test         # atau: mvn -q test
make clean
```
Jalankan dari **root repository** (map dan config dibaca dari `config/`). Opsi: `--gui`, `--map FILE`, `--no-kick`, `--help`.
Pengaturan lain: `config/settings.properties`. Log (SLF4J, nama thread ikut tercatat): `logs/nangor-blast.log`.

## Kontrol
| Aksi | Player 1 | Player 2 (co-op) |
|---|---|---|
| Gerak | W A S D (panah di mode 1 pemain) | I J K L / panah |
| Pasang bomb | B / Spasi | U / Enter |
| Normal / Pumped / Remote | 1 / 2 atau E / 3 | 7 / 8 / 9 (atau Y / O / H) |
| Detonate Remote | Q | M |
| Pause | P / Esc | (sama) |

Menu: angka 1-6, atau W/S + Enter, atau klik (GUI). Layar pause dan game over: lihat tombol di layar.
Di terminal hanya satu tombol tahan yang terbaca; co-op paling nyaman di `--gui` (tombol tahan dua pemain terbaca bersamaan).

## Status Fitur (spesifikasi)
| Kode | Fitur | Status |
|---|---|---|
| F00 | Inisialisasi, validasi map (14x10, spawn, jalur), restart | Selesai + tes |
| F01 | Player: gerak real-time, nyawa 3/maks 5, respawn kebal 1,5 dtk | Selesai + tes |
| F02 | Normal (3 dtk) / Pumped (4,5 dtk, +2 range maks 7) / Remote Bomb | Selesai + tes |
| F03 | Explosion 0,5 dtk, rantai terbatas, damage sekali per ledakan | Selesai + tes |
| F04 | Indestructible / Destructible / Reinforced Block | Selesai + tes |
| F05 | 5 Normal Enemy (patrol + chase), Draco 2 fase dengan 4 serangan | Selesai + tes |
| F06 | Power-Up 30%, Remote Detonator dijamin | Selesai + tes |
| F07 | Map Green Garden | Selesai |
| F08 | Score (musuh, bonus nyawa, bonus waktu), high score | Selesai + tes |
| F09 | Menu, state (MENU/HELP/PLAYING/PAUSED/WIN/LOSE), game process, pause | Selesai + tes integrasi |
| B01 | GUI Swing (animasi halus, partikel, HUD, klik mouse) | Selesai |
| B02 | Bomb Kick | Selesai (`--no-kick` untuk mematikan) |
| B03 | Map Maker (lukis, validasi dengan validator game, simpan/muat) | Selesai |
| B04 | Local Multiplayer co-op 2 pemain | Selesai |
| B05 | Design Pattern | Lihat di bawah |
| BXX | Kreativitas: papan high score persisten, rute patroli otomatis untuk map buatan, tampilan Map Maker senada game | Selesai |

Belum dikerjakan di repo ini: buklet PDF (A5, maks. 15 hlm), Log Activity, dan class diagram final.

## Arsitektur
| Paket | Isi |
|---|---|
| `nangor.core` | `GameEngine`, `GameSnapshot`, `Player`, `Bomb` (+3 jenis), `BombType`, `Explosion`, `Block`, `PowerUp(Type)`, `Position`, `Direction`, `GameState`, `GameCommand`, `Score*`, `HighScoreStore`, `ScoreBoard`, `EventBus<E>` |
| `nangor.core.map` | `MapDefinition`, `MapLoader`, `MapValidator`, `Tile` + 4 turunan |
| `nangor.core.enemy` | `Enemy`, `PatrolEnemy`, `ChaseEnemy`, `Draco`, `EnemyManager`, `GreenGardenConfig` |
| `nangor.runtime` | `Main`, `GameLoop`, `KeyBindings`, `InputMapper`, `InputReader`, `ExtraCommands` |
| `nangor.ui` | `TerminalRenderer`, `RawTerminal` (JLine), `Hud` |
| `nangor.ui.swing` | `SwingRenderer`, `GameView`, `Sprites`, `Particles`, `Theme` |
| `nangor.tools` | `MapMakerApp`, `MapMakerFrame`, `MapEditorModel` |

Engine tidak pernah menggambar: ia menghasilkan `GameSnapshot` (immutable). Terminal dan GUI sama-sama hanya membaca snapshot,
sehingga satu engine melayani dua tampilan. Perubahan terhadap kode teman: lihat `doc/PATCH_TEMAN.md`.

## Konsep OOP
- **Inheritance / abstract / interface / polymorphism**: `Entity` -> `Player`/`Bomb`/`Explosion`/`PowerUp`; `Bomb` -> 3 jenis; `Tile` -> 4; `Enemy` -> `PatrolEnemy` -> `ChaseEnemy`, `Draco`; `GameCommand`, `Renderer`, `KeySource`.
- **Generics**: `EventBus<E>`, `BlockingQueue<Integer>`, `Optional<GameCommand>`, `Map<Position, Block>`.
- **Exceptions**: `MapValidationException` (checked, membawa daftar masalah); `GameEngine.handle` mencegah command yang gagal menjatuhkan loop.
- **Collections**: `List`, `Set`, `Deque` (BFS, rantai ledakan), `IdentityHashMap`, `EnumMap`-style bindings.
- **Concurrency**: tiga thread bernama - `input-reader`, `game-loop` (satu-satunya yang menyentuh engine), `io-writer`; di GUI input datang dari thread EDT lewat `BlockingQueue`.
  Hasil dari thread lain dikembalikan ke game loop lewat antrean `inbox`, jadi engine tidak butuh `synchronized`/lock dan bebas deadlock. `HighScoreStore` memakai lock dan tulis-atomik.

## Design Pattern
| Pattern | Lokasi | Alasan |
|---|---|---|
| Command | `GameCommand`, `ExtraCommands`, `KeyBindings` | Input dipisah dari aksi; kontrol P2 dan tes tanpa terminal |
| Observer | `EventBus<E>`, `GameEvent` | Engine memberi tahu high score, Map Maker, exit tanpa mengenal mereka |
| Factory Method | `BombType.create` | Satu titik pembuatan Normal/Pumped/Remote Bomb |
| Strategy | `Renderer` (terminal vs Swing), `KeySource`, `PowerUpType.apply` | Tampilan dapat ditukar tanpa mengubah engine/loop |
| State | `GameState.after(Action)`, `DracoState` | Alur game dan siklus boss eksplisit |
| Template Method | `Tile`, `Enemy` | Kerangka tetap, detail di subclass |
| Facade | `RawTerminal`, `GameSnapshot` | Antarmuka kecil di atas JLine / state engine |

SOLID: **S** (`Hud`, `Sprites`, `HighScoreStore`, `ScoreCalculator` masing-masing satu tugas), **O** (tambah renderer/bomb/tile tanpa ubah kode lama),
**L** (semua `Bomb`/`Tile`/`Enemy` dipakai lewat tipe induk), **I** (`Renderer`, `KeySource`, `World`-style view kecil), **D** (loop bergantung pada `Renderer`/`KeySource`).

## Pengujian
`make test` menjalankan 153 tes JUnit 5: aturan blok/bomb/player (termasuk tes asli tim yang dipindah ke JUnit), engine (ledakan, rantai, Reinforced Block,
Remote Bomb, Bomb Kick, co-op, WIN/LOSE, pause, restart), Draco (peringatan 1 dtk, jendela rentan 4 dtk, fase 2, tidak mengulang serangan),
skor dan high score (termasuk konkurensi), `InputMapper`, `GameLoop` dengan thread asli, frame terminal, Map Maker, dan GUI (dilewati otomatis bila headless).
Untuk GUI di server tanpa layar: `xvfb-run make test`.

## Pembagian Tugas
| Branch | Pemilik | NIM | Tugas |
|---|---|---|---|
| `feature/f00-f07-map` | Muhammad Rizqi Azhar | 18225103 | Fondasi MapDefinition, validasi, dan map stasiun |
| `feature/f01-f09-core` | Natasha Aurellia | 18225101 | Player, command, input, dan state flow |
| `feature/f02-f04-f06-combat` | Banu Agil Triyanto | 18225109 | Bomb, explosion, block, dan power-up |
| `feature/f05-enemies-draco` | Muhammad Rizqi Azhar | 18225103 | Normal Enemy, Draco, dan movement strategy |
| `feature/f08-f09-ui` | Herlambang Setiaji Prabowo | 18224113 | Score, HUD, terminal, GUI, integrasi, tes, dan dokumentasi |
