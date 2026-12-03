package nangor.core.map;

import nangor.core.Position;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// baca file map, bangun MapDefinition, cek valid
public class MapLoader {

    // convert dari simbol di config jadi tile beneran
    private static Tile createTile(char symbol) throws MapValidationException {
        return switch (symbol) {
            case '#' -> new WallTile();
            case 'D' -> new DestructibleBlock();
            case 'R' -> new ReinforcedBlock();
            case '.', 'P', 'E', 'B', 'X' -> {
                yield new FloorTile();
            }
            default -> throw new MapValidationException("Simbol tidak dikenal '" + symbol + "'");
        };
    }

    /**
     * Baca file lalu bangun MapDefinition yang sudah dicek valid.
     *
     * @param path lokasi file, mis. Path.of("config", "green_garden.map")
     * @throws IOException kalau file tidak bisa dibaca
     * @throws MapValidationException kalau isi file salah
     */
    public static MapDefinition load(Path path) throws IOException, MapValidationException {
        return fromLines(Files.readAllLines(path));
    }

    /**
     * Bangun MapDefinition dari baris-baris teks, lalu cek valid.
     * Dipakai load(), Map Maker, dan Random Generator, supaya semuanya divalidasi lewat jalur yang sama.
     *
     * @param lines 10 baris, masing-masing 14 karakter
     * @throws MapValidationException kalau isi map salah
     */
    public static MapDefinition fromLines(List<String> lines) throws MapValidationException {
        // 1. Cek ukuran: 10 baris, tiap baris 14 karakter.
        if (lines.size() != MapDefinition.HEIGHT) {
            throw new MapValidationException("Ukuran map harus 14 x 10");
        }
        for (String line : lines) {
            if (line.length() != MapDefinition.WIDTH) {
                throw new MapValidationException("Ukuran map harus 14 x 10");
            }
        }

        // 2. Siapkan wadah hasil.
        Tile[][] grid = new Tile[MapDefinition.HEIGHT][MapDefinition.WIDTH];
        Position playerSpawn = null;
        Position bossSpawn = null;
        Position exit = null;
        List<Position> enemySpawns = new ArrayList<>();
        int playerCount = 0;
        int bossCount = 0;
        int exitCount = 0;

        // 3. Baca karakter satu per satu: y = baris, x = kolom.
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            for (int x = 0; x < MapDefinition.WIDTH; x++) {
                char c = lines.get(y).charAt(x);
                grid[y][x] = createTile(c);
                switch (c) {
                    case 'P' -> {
                        playerSpawn = new Position(x, y);
                        playerCount++;
                    }
                    case 'E' -> enemySpawns.add(new Position(x, y));
                    case 'B' -> {
                        bossSpawn = new Position(x, y);
                        bossCount++;
                    }
                    case 'X' -> {
                        exit = new Position(x, y);
                        exitCount++;
                    }
                    default -> {}
                }
            }
        }

        // 4. Dihitung di sini karena 'P' kedua menimpa playerSpawn, jadi validator tidak bisa melihatnya.
        if (playerCount != 1 || bossCount != 1 || exitCount != 1) {
            throw new MapValidationException("Map harus punya tepat 1 Player, 1 Boss, 1 Exit");
        }

        // 5. Bangun map lalu cek aturan lainnya.
        MapDefinition map = new MapDefinition(grid, playerSpawn, enemySpawns, bossSpawn, exit);
        MapValidator.validate(map);
        return map;
    }
}
