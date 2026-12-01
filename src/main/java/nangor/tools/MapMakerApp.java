package nangor.tools;

import java.nio.file.Path;
import javax.swing.SwingUtilities;

/** Titik masuk mandiri Map Maker: {@code java -cp nangor-blast.jar nangor.tools.MapMakerApp [file-simpan]}. */
public final class MapMakerApp {
    public static final Path DEFAULT_SAVE = Path.of("config", "custom.map");

    private MapMakerApp() { }

    public static String describe(char c) {
        return switch (c) {
            case '#' -> "Indestructible Block";
            case 'D' -> "Destructible Block";
            case 'R' -> "Reinforced Block (hanya Pumped Bomb)";
            case '.' -> "Lantai";
            case 'P' -> "Spawn Player (hanya 1)";
            case 'E' -> "Spawn Normal Enemy (tepat 5)";
            case 'B' -> "Spawn Boss (hanya 1)";
            default -> "Pintu keluar (hanya 1)";
        };
    }

    public static void main(String[] args) {
        Path target = args.length > 0 ? Path.of(args[0]) : DEFAULT_SAVE;
        SwingUtilities.invokeLater(() -> {
            MapMakerFrame f = new MapMakerFrame(target);
            f.setDefaultCloseOperation(javax.swing.JFrame.EXIT_ON_CLOSE);
            f.setVisible(true);
        });
    }
}
