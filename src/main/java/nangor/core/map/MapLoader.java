package nangor.core.map;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/** Membaca dan memvalidasi map sesuai F00.3. */
public final class MapLoader {
    private static final String MAP_FILE = "green-garden.map";
    private static final String SETTINGS_FILE = "green-garden.properties";
    private static final String PVP_MAP_FILE = "pvp-arena.map";
    private static final int NORMAL_ENEMIES = 5;

    private MapLoader() { }

    /** @param directory folder konfigurasi, atau null untuk konfigurasi bawaan di dalam JAR */
    public static MapDefinition load(Path directory) throws MapValidationException {
        try (InputStream map = open(directory, MAP_FILE); InputStream settings = open(directory, SETTINGS_FILE)) {
            Properties properties = new Properties();
            properties.load(settings);
            return parse(new String(map.readAllBytes(), StandardCharsets.UTF_8).lines().toList(), properties);
        } catch (IOException e) {
            throw new MapValidationException("Gagal membaca map: " + e.getMessage(), e);
        }
    }

    /** Map arena PvP dari folder konfigurasi, atau bawaan JAR bila directory null. */
    public static MapDefinition loadPvp(Path directory) throws MapValidationException {
        try (InputStream map = open(directory, PVP_MAP_FILE)) {
            return parsePvp(new String(map.readAllBytes(), StandardCharsets.UTF_8).lines().toList());
        } catch (IOException e) {
            throw new MapValidationException("Gagal membaca map PvP: " + e.getMessage(), e);
        }
    }

    /** Validator PvP: 14x10, batas #, hanya simbol # . P, tepat 2 P yang saling terjangkau. */
    public static MapDefinition parsePvp(List<String> rows) throws MapValidationException {
        requireSize(rows);
        validateTiles(rows, "#.P");
        List<Position> players = find(rows, 'P');
        if (players.size() != 2) {
            throw new MapValidationException("Map PvP memerlukan tepat 2 P");
        }
        if (!reachable(rows, players.get(0), false).contains(players.get(1))) {
            throw new MapValidationException("Kedua spawn PvP harus saling terjangkau");
        }
        return new MapDefinition(rows, players.get(0), players.get(1));
    }

    private static InputStream open(Path directory, String name) throws IOException {
        if (directory != null) {
            return Files.newInputStream(directory.resolve(name));
        }
        InputStream resource = MapLoader.class.getResourceAsStream("/config/" + name);
        if (resource == null) {
            throw new IOException("Konfigurasi bawaan tidak ditemukan: " + name);
        }
        return resource;
    }

    /** Map buatan pemain: power-up ditulis langsung pada grid; arena dan rute patrol diturunkan otomatis. */
    public static MapDefinition custom(List<String> tiles) throws MapValidationException {
        requireSize(tiles);
        List<String> rows = new ArrayList<>();
        Map<Position, PowerUpType> items = new LinkedHashMap<>();
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            char[] row = tiles.get(y).toCharArray();
            for (int x = 0; x < row.length; x++) {
                for (PowerUpType type : PowerUpType.values()) {
                    if (row[x] == type.symbol) {
                        items.put(new Position(x, y), type);
                        row[x] = '.';
                        break;
                    }
                }
            }
            rows.add(new String(row));
        }
        Properties settings = new Properties();
        Position remote = items.entrySet().stream()
                .filter(e -> e.getValue() == PowerUpType.REMOTE)
                .map(Map.Entry::getKey).findFirst()
                .orElseThrow(() -> new MapValidationException("Tempatkan Remote (r) pada map"));
        settings.setProperty("remote", format(remote));
        int enemy = 0;
        for (Position p : find(rows, 'B')) {
            settings.setProperty("arena", Math.max(1, p.x() - 2) + "," + Math.max(1, p.y() - 2) + ","
                    + Math.min(MapDefinition.WIDTH - 2, p.x() + 2) + "," + Math.min(MapDefinition.HEIGHT - 2, p.y() + 2));
        }
        for (Position spawn : find(rows, 'E')) {
            Position neighbor = Arrays.stream(Direction.values()).map(spawn::step)
                    .filter(p -> MapDefinition.inside(p) && ".E".indexOf(symbol(rows, p)) >= 0)
                    .findFirst()
                    .orElseThrow(() -> new MapValidationException("Enemy perlu tile kosong bertetangga untuk patrol"));
            settings.setProperty("enemy." + enemy,
                    (enemy % 2 == 0 ? "CHASE;" : "PATROL;") + format(spawn) + ";" + format(neighbor));
            enemy++;
        }
        MapDefinition parsed = parse(rows, settings);
        if (!reachable(rows, parsed.playerSpawn(), true).containsAll(items.keySet())) {
            throw new MapValidationException("Power-up tidak dapat dicapai");
        }
        return new MapDefinition(parsed.rows(), parsed.playerSpawn(), parsed.bossSpawn(), parsed.exit(),
                parsed.remote(), parsed.enemies(), parsed.arena(), items);
    }

    public static MapDefinition parse(List<String> rows, Properties settings) throws MapValidationException {
        requireSize(rows);
        validateTiles(rows);
        List<Position> players = find(rows, 'P');
        List<Position> bosses = find(rows, 'B');
        List<Position> exits = find(rows, 'X');
        List<Position> spawns = find(rows, 'E');
        if (players.size() != 1 || bosses.size() != 1 || exits.size() != 1 || spawns.size() != NORMAL_ENEMIES) {
            throw new MapValidationException("Diperlukan tepat 1 P, 5 E, 1 B, dan 1 X");
        }
        if (find(rows, 'D').isEmpty() || find(rows, 'R').isEmpty()) {
            throw new MapValidationException("Green Garden memerlukan D dan R");
        }
        Position playerSpawn = players.get(0);
        Position bossSpawn = bosses.get(0);
        try {
            Position remote = position(settings.getProperty("remote"));
            Arena arena = arena(settings.getProperty("arena", ""), bossSpawn);
            if (!MapDefinition.inside(remote) || symbol(rows, remote) != '.') {
                throw new IllegalArgumentException("Remote Detonator harus di tile kosong");
            }
            List<EnemySpec> enemies = new ArrayList<>();
            for (int i = 0; i < NORMAL_ENEMIES; i++) {
                enemies.add(enemy(rows, settings.getProperty("enemy." + i, ""), spawns.get(i), i));
            }
            List<Position> targets = new ArrayList<>(spawns);
            targets.addAll(List.of(bossSpawn, exits.get(0), remote));
            Set<Position> reachableAfterBreaking = reachable(rows, playerSpawn, true);
            if (!reachableAfterBreaking.containsAll(targets)) {
                throw new IllegalArgumentException("Spawn/boss/exit/Remote tidak dapat dicapai setelah D/R dihancurkan");
            }
            if (Pathfinder.nearest(playerSpawn, p -> !p.equals(bossSpawn) && reachableAfterBreaking.contains(p),
                    arena::contains).isEmpty()) {
                throw new IllegalArgumentException("Pemain harus bisa masuk arena tanpa melewati tile spawn Draco");
            }
            if (!reachable(rows, playerSpawn, false).contains(remote)) {
                throw new IllegalArgumentException("Remote jaminan harus dapat dicapai tanpa menghancurkan block");
            }
            return new MapDefinition(rows, playerSpawn, bossSpawn, exits.get(0), remote, enemies, arena, Map.of());
        } catch (IllegalArgumentException e) {
            throw new MapValidationException("Konfigurasi map tidak valid: " + e.getMessage(), e);
        }
    }

    private static void requireSize(List<String> rows) throws MapValidationException {
        if (rows.size() != MapDefinition.HEIGHT || rows.stream().anyMatch(r -> r.length() != MapDefinition.WIDTH)) {
            throw new MapValidationException("Map harus berukuran 14 x 10 tile");
        }
    }

    private static void validateTiles(List<String> rows) throws MapValidationException {
        validateTiles(rows, "#.DRPEBX");
    }

    private static void validateTiles(List<String> rows, String allowed) throws MapValidationException {
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            for (int x = 0; x < MapDefinition.WIDTH; x++) {
                char c = rows.get(y).charAt(x);
                if (allowed.indexOf(c) < 0) {
                    throw new MapValidationException("Simbol map A tidak dikenal: " + c);
                }
                boolean border = x == 0 || y == 0 || x == MapDefinition.WIDTH - 1 || y == MapDefinition.HEIGHT - 1;
                if (border && c != '#') {
                    throw new MapValidationException("Batas map harus berupa #");
                }
            }
        }
    }

    private static Arena arena(String value, Position boss) {
        int[] a = Arrays.stream(value.split(",")).mapToInt(Integer::parseInt).toArray();
        if (a.length != 4) {
            throw new IllegalArgumentException("arena perlu 4 koordinat");
        }
        Arena arena = new Arena(a[0], a[1], a[2], a[3]);
        if (a[0] < 1 || a[1] < 1 || a[2] >= MapDefinition.WIDTH - 1 || a[3] >= MapDefinition.HEIGHT - 1
                || a[0] > a[2] || a[1] > a[3] || !arena.contains(boss)) {
            throw new IllegalArgumentException("Area boss tidak valid");
        }
        return arena;
    }

    private static EnemySpec enemy(List<String> rows, String value, Position spawn, int index) {
        String[] fields = value.split(";");
        if (fields.length < 3 || !(fields[0].equals("PATROL") || fields[0].equals("CHASE"))) {
            throw new IllegalArgumentException("Rute enemy " + index + " tidak valid");
        }
        List<Position> route = new ArrayList<>();
        for (int i = 1; i < fields.length; i++) {
            Position p = position(fields[i]);
            if (!MapDefinition.inside(p) || Block.fromSymbol(symbol(rows, p)) != null) {
                throw new IllegalArgumentException("Rute patrol terhalang");
            }
            if (!route.isEmpty() && route.get(route.size() - 1).distance(p) != 1) {
                throw new IllegalArgumentException("Rute patrol harus bertetangga");
            }
            route.add(p);
        }
        if (!route.get(0).equals(spawn)) {
            throw new IllegalArgumentException("Rute tidak dimulai pada spawn enemy " + index);
        }
        return new EnemySpec(fields[0].equals("CHASE"), route);
    }

    private static Set<Position> reachable(List<String> rows, Position start, boolean canBreak) {
        return Pathfinder.reachable(start, p -> {
            if (!MapDefinition.inside(p)) {
                return false;
            }
            Block block = Block.fromSymbol(symbol(rows, p));
            return block == null || canBreak && block != Block.INDESTRUCTIBLE;
        });
    }

    private static List<Position> find(List<String> rows, char symbol) {
        List<Position> found = new ArrayList<>();
        for (int y = 0; y < rows.size(); y++) {
            for (int x = 0; x < rows.get(y).length(); x++) {
                if (rows.get(y).charAt(x) == symbol) {
                    found.add(new Position(x, y));
                }
            }
        }
        return found;
    }

    private static char symbol(List<String> rows, Position p) {
        return rows.get(p.y()).charAt(p.x());
    }

    private static String format(Position p) {
        return p.x() + "," + p.y();
    }

    private static Position position(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Koordinat hilang");
        }
        String[] xy = value.split(",");
        if (xy.length != 2) {
            throw new IllegalArgumentException("Koordinat perlu x,y");
        }
        return new Position(Integer.parseInt(xy[0].trim()), Integer.parseInt(xy[1].trim()));
    }
}
