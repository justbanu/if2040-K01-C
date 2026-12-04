package nangor.terminal;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.Reader;
import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.InfoCmp.Capability;

/** Adapter JLine: raw mode dan layar alternatif; keadaan terminal dipulihkan saat ditutup. */
public final class ConsoleTerminal implements AutoCloseable {
    private final Terminal terminal;
    private final Attributes original;

    private ConsoleTerminal(Terminal terminal) {
        this.terminal = terminal;
        original = terminal.enterRawMode();
        terminal.puts(Capability.enter_ca_mode);
        terminal.puts(Capability.cursor_invisible);
        terminal.puts(Capability.clear_screen);
        terminal.flush();
    }

    /** @param onInterrupt dipanggil saat Ctrl+C */
    public static ConsoleTerminal open(Runnable onInterrupt) throws IOException {
        Terminal terminal;
        try {
            terminal = TerminalBuilder.builder().system(true).dumb(false).build();
        } catch (IllegalStateException e) {
            throw new IOException("Butuh terminal interaktif; gunakan --plain untuk input pipe atau --gui.", e);
        }
        terminal.handle(Terminal.Signal.INT, signal -> onInterrupt.run());
        return new ConsoleTerminal(terminal);
    }

    public Reader reader() { return terminal.reader(); }

    public PrintWriter writer() { return terminal.writer(); }

    @Override
    public void close() throws IOException {
        terminal.puts(Capability.cursor_visible);
        terminal.puts(Capability.exit_ca_mode);
        terminal.setAttributes(original);
        terminal.flush();
        terminal.close();
    }
}
