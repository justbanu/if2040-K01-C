package nangor.core;

public interface Renderer {
    /** @param selected indeks pilihan menu yang disorot ({@link MenuOption#ordinal()}) */
    void renderMenu(int selected);

    void renderHowToPlay();

    void renderGame(GameSnapshot s);

    /** @param selected 0 = Resume, 1 = Restart, 2 = Main Menu */
    void renderPause(int selected);

    void renderGameOver(GameSnapshot s);

    /** Pesan kesalahan singkat (map tidak valid, input salah) yang ditampilkan di atas layar yang sedang tampil. */
    void renderError(String message);

    /** Dipanggil sekali saat program berhenti agar jendela/terminal dibersihkan. */
    default void close() { }
}
