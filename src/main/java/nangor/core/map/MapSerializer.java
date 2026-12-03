package nangor.core.map;

import nangor.core.Position;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Kebalikan MapLoader: mengubah map menjadi teks dan menulisnya ke file .map.
 */
public class MapSerializer {

    /**
     * Ubah MapDefinition jadi 10 baris teks (14 karakter per baris), format sama dengan file .map.
     * Catatan: DestructibleBlock yang sudah hancur tertulis '.', itu wajar.
     */
    public static List<String> toLines(MapDefinition map) {
        // 1. Salin simbol tile ke array char 2D: chars[y][x].
        char[][] chars = new char[MapDefinition.HEIGHT][MapDefinition.WIDTH];
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            for (int x = 0; x < MapDefinition.WIDTH; x++) {
                chars[y][x] = map.getTile(new Position(x, y)).getSymbol();
            }
        }

        // 2. Spawn berdiri di FloorTile ('.'), jadi simbolnya ditulis ulang di atasnya.
        put(chars, map.getPlayerSpawn(), 'P');
        for (Position enemy : map.getEnemySpawns()) {
            put(chars, enemy, 'E');
        }
        put(chars, map.getBossSpawn(), 'B');
        put(chars, map.getExit(), 'X');

        // 3. Tiap baris array jadi satu String.
        List<String> lines = new ArrayList<>();
        for (char[] row : chars) {
            lines.add(new String(row));
        }
        return lines;
    }

    private static void put(char[][] chars, Position p, char symbol) {
        chars[p.y()][p.x()] = symbol;
    }

    /** Tulis baris ke file. Folder induknya dibuat dulu kalau belum ada. */
    public static void save(List<String> lines, Path path) throws IOException {
        Path folder = path.getParent(); // null kalau path hanya nama file, mis. "a.map"
        if (folder != null) {
            Files.createDirectories(folder);
        }
        Files.write(path, lines);
    }
}
