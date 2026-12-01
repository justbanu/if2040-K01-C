package nangor.ui;

/** Tujuan tulisan terminal; dipisah agar {@link TerminalRenderer} dapat dites tanpa terminal sungguhan. */
public interface TerminalOutput {
    void write(String text);

    default int width() { return 80; }
}
