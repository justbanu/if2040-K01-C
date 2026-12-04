# Catatan pengujian (4 Desember 2026)

Lingkungan: macOS, JDK 24 (Temurin), kompilasi `--release 17`, Maven 3.9.15.

| Perintah | Hasil |
|---|---|
| `make build` | lulus; compiler memakai `-Xlint:all -Werror` |
| `make test` | 63 tes JUnit lulus, 0 gagal |
| `make smoke` | lulus: menu, input invalid, help, ganti map, gerak, bomb, pause lebih lama dari fuse, restart, keluar, mode terminal pulih |

## Mode PvP (4 Desember 2026)

Lingkungan: Linux, OpenJDK 21.0.13, Maven 3.8.7.

| Perintah | Hasil |
|---|---|
| `make test` | 86 tes JUnit lulus, 0 gagal (63 tes lama, 17 tes `PvpRulesTest`, 6 tes baru di `BonusRulesTest`, `TerminalGameTest`, dan `PlayerAndBombRulesTest`) |
| `java -jar target/nangor-blast.jar --plain --pvp --mute` | arena PvP tampil dengan P1 di (1,1), P2 di (12,8), kapasitas bomb 0/3 |
| `make smoke` | gagal di Linux ("Game did not exit"); kode sebelum mode PvP juga gagal dengan pesan yang sama |

`PvpRulesTest` menguji validator map PvP, reset perisai per jenis bomb, kapasitas 3 dan slot yang kembali saat
bomb meledak, damage tanpa respawn, kick Normal dan Pumped ke arah lawan, tabrakan antar pemain, batas
kemunculan power-up, power-up yang tetap personal, kondisi menang, serta co-op dan PvP yang tidak bisa aktif
bersamaan. Setelah perbaikan B04, tes co-op di `BonusRulesTest` memastikan dua pemain boleh menempati tile yang
sama, Remote dan Heart hanya berlaku untuk pengambil, dan Heart tidak menghidupkan pemain yang sudah habis nyawa.
`TerminalGameTest` memastikan hanya Spasi yang memasang bomb untuk P1.

Aturan `PowerUpPool`: `PlayerAndBombRulesTest` memastikan block tidak menjatuhkan Remote kedua dan hanya
menjatuhkan Heart setelah stat pemain maksimal; `PvpRulesTest` memastikan Remote muncul sekali, Bomb Up tidak
pernah muncul, Fire Up tetap muncul bila baru satu pemain yang maksimal, dan hanya Heart bila keduanya maksimal.

Screenshot di `img/` dirender dari komponen Swing tanpa menampilkan jendela.

## Belum diuji
- Linux, WSL, Windows.
- Edisi web di browser dan workflow GitHub Actions (belum pernah dijalankan untuk repo ini).
- Bunyi efek suara didengar langsung; tes hanya memakai perangkat tiruan.
- Klik manual pada GUI, dialog simpan/muat, dan permainan dua orang.
- Mode PvP di GUI dan dimainkan dua orang secara langsung.
- Penyebab `make smoke` gagal di Linux.
