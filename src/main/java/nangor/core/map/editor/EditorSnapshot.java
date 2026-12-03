package nangor.core.map.editor;

import nangor.core.Position;

/**
 * Salinan keadaan editor untuk dirender oleh Terminal (aman dibaca dari thread lain karena
 * hanya salinan nilai, bukan referensi ke MapEditor). Sama gagasannya dengan GameSnapshot.
 * SUDAH JADI.
 *
 * @param grid simbol map [baris][kolom], salinan
 * @param cursor posisi kursor
 * @param tool alat terpilih
 * @param enemyCount jumlah spawn enemy yang sudah ditaruh (target 5)
 * @param message pesan terakhir (error validasi / "Tersimpan"), boleh kosong
 */
public record EditorSnapshot(char[][] grid, Position cursor, EditorTool tool, int enemyCount, String message) {
}
