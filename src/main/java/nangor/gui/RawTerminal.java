package nangor.ui;

import java.io.IOException;
import nangor.runtime.KeyBindings;
import nangor.runtime.KeySource;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.NonBlockingReader;

/** Pembungkus JLine: mode raw (tanpa Enter), sumber tombol, dan tempat menulis ke layar. */
public final class RawTerminal implements KeySource, TerminalOutput, AutoCloseable {
    private final Terminal terminal;
    private final NonBlockingReader reader;
    private final Attributes saved;
    private volatile boolean restored;

    public RawTerminal() throws IOException {
        this.terminal = TerminalBuilder.builder().system(true).build();
        this.saved = terminal.enterRawMode();
        this.reader = terminal.reader();
        write("\033[?25l"); // sembunyikan kursor
    }

    /** Aman dipanggil berkali-kali (shutdown hook + penutupan normal). */
    public synchronized void restore() {
        if (restored) return;
        restored = true;
        write("\033[?25h\033[0m\n");
        terminal.setAttributes(saved);
    }

    @Override public void write(String text) {
        terminal.writer().print(text);
        terminal.writer().flush();
    }

    @Override public int width() { return Math.max(20, terminal.getWidth()); }

    /** Satu tombol dengan timeout 40 ms; urutan escape panah dikonversi ke kode KeyBindings. */
    @Override
    public int readKey() {
        try {
            int c = reader.read(40);
            if (c == NonBlockingReader.READ_EXPIRED) return NONE;
            if (c < 0) return KeyBindings.EOF;
            if (c == 27) {
                int c2 = reader.read(25);
                if (c2 == '[' || c2 == 'O') {
                    int c3 = reader.read(25);
                    return switch (c3) {
                        case 'A' -> KeyBindings.UP;
                        case 'B' -> KeyBindings.DOWN;
                        case 'C' -> KeyBindings.RIGHT;
                        case 'D' -> KeyBindings.LEFT;
                        default -> NONE;
                    };
                }
                return 'p'; // Esc sendirian = pause
            }
            return c;
        } catch (IOException e) {
            return KeyBindings.EOF;
        }
    }

    @Override public void close() { restore(); }
}
