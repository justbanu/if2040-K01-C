# Catatan pengujian (4 Desember 2026)

Lingkungan: macOS, JDK 24 (Temurin), kompilasi `--release 17`, Maven 3.9.15.

| Perintah | Hasil |
|---|---|
| `make build` | lulus; compiler memakai `-Xlint:all -Werror` |
| `make test` | 63 tes JUnit lulus, 0 gagal |
| `make smoke` | lulus: menu, input invalid, help, ganti map, gerak, bomb, pause lebih lama dari fuse, restart, keluar, mode terminal pulih |

Screenshot di `img/` dirender dari komponen Swing tanpa menampilkan jendela.

## Belum diuji
- Linux, WSL, Windows.
- Edisi web di browser dan workflow GitHub Actions (belum pernah dijalankan untuk repo ini).
- Bunyi efek suara didengar langsung; tes hanya memakai perangkat tiruan.
- Klik manual pada GUI, dialog simpan/muat, dan permainan dua orang.
