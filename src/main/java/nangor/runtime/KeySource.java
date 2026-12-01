package nangor.runtime;

/** Sumber tombol (terminal atau jendela Swing). Kode tombol mengikuti {@link KeyBindings}. */
public interface KeySource {
    int NONE = -2; // tidak ada tombol sampai timeout

    /** Menunggu tombol berikutnya (puluhan milidetik). Mengembalikan kode, {@link KeyBindings#EOF}, atau {@link #NONE}. */
    int readKey();
}
