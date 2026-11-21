package nangor.core.map;

/**
 * Dilempar kalau file map salah (ukuran, simbol, jumlah spawn, tidak ada jalur).
 * Kalau ini terjadi, permainan TIDAK dimulai dan pesannya ditampilkan ke pemain.
 */
public class MapValidationException extends Exception {
    public MapValidationException(String message) {
        super(message);
    }
}
