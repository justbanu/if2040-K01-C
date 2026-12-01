package nangor.ui;

import java.util.List;
import nangor.core.GameSnapshot;
import nangor.core.GameState;
import nangor.core.MenuOption;
import nangor.core.Renderer;
import nangor.core.ScoreBoard;

/** Renderer CLI dengan warna ANSI. Satu frame ditulis sekaligus dari buffer, jadi tidak berkedip. */
public final class TerminalRenderer implements Renderer {
    private static final String RESET = "\033[0m";
    private static final String HOME = "\033[H";
    private static final String CLEAR_LINE = "\033[K";
    private static final String CLEAR_REST = "\033[J";

    private final TerminalOutput out;
    private final ScoreBoard scores;
    private final StringBuilder frame = new StringBuilder(4096);
    private String lastScreen = "";

    public TerminalRenderer(TerminalOutput out, ScoreBoard scores) {
        this.out = out;
        this.scores = scores;
    }

    @Override
    public void renderGame(GameSnapshot s) {
        begin("game");
        line("\033[1;36m" + Hud.header(s) + RESET);
        for (char[] row : s.composed()) {
            StringBuilder sb = new StringBuilder("  ");
            for (char c : row) sb.append(colorize(c));
            line(sb.toString());
        }
        List<String> hud = Hud.lines(s);
        for (int i = 1; i < hud.size(); i++) line(hud.get(i));
        line("\033[2mP pause | B bomb | 1/2/3 jenis bomb | Q detonate\033[0m");
        flush();
    }

    @Override
    public void renderMenu(int selected) {
        begin("menu");
        line("\033[1;33m  _  _   _   _  _  ___  ___  ___   ___ _      _   ___ _____ \033[0m");
        line("\033[1;33m | \\| | /_\\ | \\| |/ __|/ _ \\| _ \\ | _ ) |    /_\\ / __|_   _|\033[0m");
        line("\033[1;33m | .` |/ _ \\| .` | (_ | (_) |   / | _ \\ |__ / _ \\\\__ \\ | |  \033[0m");
        line("\033[1;33m |_|\\_/_/ \\_\\_|\\_|\\___|\\___/|_|_\\ |___/____/_/ \\_\\___/ |_|  \033[0m");
        line("");
        MenuOption[] opts = MenuOption.values();
        for (int i = 0; i < opts.length; i++) {
            String text = (i + 1) + ". " + opts[i].label();
            line(i == selected ? "  \033[1;30;47m> " + text + " \033[0m  \033[2m" + opts[i].hint() + RESET : "    " + text);
        }
        line("");
        line("  W/S atau angka untuk memilih, Enter untuk konfirmasi");
        List<Integer> top = scores.top();
        if (!top.isEmpty()) {
            line("");
            line("  \033[1mHigh Score\033[0m");
            for (int i = 0; i < top.size(); i++) line(String.format("  %d. %06d", i + 1, top.get(i)));
        }
        flush();
    }

    @Override
    public void renderHowToPlay() {
        begin("howto");
        for (String l : Hud.howToPlayLines()) line(l);
        flush();
    }

    @Override
    public void renderPause(int selected) {
        begin("pause");
        line("\033[1;33m=== PAUSED ===\033[0m");
        line("");
        String[] items = {"Resume", "Restart", "Back to Main Menu"};
        for (int i = 0; i < items.length; i++) line(i == selected ? "  \033[1;30;47m> " + items[i] + " \033[0m" : "    " + items[i]);
        line("");
        line("W/S pilih, Enter konfirmasi, P lanjut, R restart, M menu");
        flush();
    }

    @Override
    public void renderGameOver(GameSnapshot s) {
        begin("gameover");
        String color = s.state() == GameState.WIN ? "\033[1;32m" : "\033[1;31m";
        for (String l : Hud.gameOverLines(s)) line(color + l + RESET);
        flush();
    }

    @Override
    public void renderError(String message) {
        if (message == null) return;
        out.write("\033[1;31m  ! " + message + RESET + CLEAR_LINE + "\n");
    }

    static String colorize(char c) {
        String color = switch (c) {
            case '#' -> "\033[90m";
            case 'D' -> "\033[33m";
            case 'R' -> "\033[1;34m";
            case 'P' -> "\033[1;32m";
            case '2' -> "\033[1;36m";
            case 'E' -> "\033[31m";
            case 'B' -> "\033[1;35m";
            case 'X' -> "\033[1;32m";
            case '*' -> "\033[1;33m";
            case '^' -> "\033[1;31m";
            case '!' -> "\033[1;33m";
            case 'o', 'O', '@' -> "\033[1;37m";
            case '+', 'f', 's', 'r', 'h' -> "\033[1;36m";
            default -> "\033[2m";
        };
        return color + c + " " + RESET;
    }

    private void begin(String screen) {
        frame.setLength(0);
        if (!screen.equals(lastScreen)) { frame.append("\033[2J"); lastScreen = screen; }
        frame.append(HOME);
    }

    private void line(String text) { frame.append(text).append(CLEAR_LINE).append('\n'); }

    private void flush() {
        frame.append(CLEAR_REST);
        out.write(frame.toString());
    }
}
