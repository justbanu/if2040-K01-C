package nangor.core.map.generator;

/**
 * Dilempar kalau generator gagal menghasilkan map valid setelah semua percobaan.
 * Pemanggil (GameEngine) menangkapnya lalu memakai map default dan menampilkan pesan.
 * SUDAH JADI.
 */
public class MapGenerationException extends Exception {
    public MapGenerationException(String message) { super(message); }
}
