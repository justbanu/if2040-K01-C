package nangor.core.map.editor;

import nangor.core.Direction;
import nangor.core.Position;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.core.map.MapSerializer;
import nangor.core.map.MapValidationException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Logika Map Maker (bonus B03). TIDAK ada kode terminal di sini: class ini hanya menyimpan
 * grid simbol + kursor dan menyediakan operasi edit. Terminal (renderer + input) memanggil
 * method-nya lewat EditorCommand. Map disimpan sebagai grid karakter (format sama dengan
 * file .map), jadi validasi dan penyimpanan cukup memakai MapLoader dan MapSerializer.
 *
 * Alur pemakaian: new MapEditor() -> moveCursor / selectTool / placeSelected ... ->
 * validate() -> save(path) atau build() (untuk test-play).
 *
 * Pola desain (untuk buklet): BUILDER. Map disusun bertahap, lalu build() menghasilkan
 * MapDefinition yang sudah valid.
 *
 * Aturan editor:
 *   - Tepi map (baris/kolom paling luar) dikunci sebagai tembok, tidak bisa diubah.
 *   - Hanya 1 Player, 1 Boss, 1 Exit: menaruh yang baru MEMINDAHKAN yang lama (yang lama jadi '.').
 *   - Maksimal 5 Enemy: kalau sudah 5, tolak dengan pesan.
 */
public class MapEditor {

    public static final int MAX_ENEMIES = 5;

    private final char[][] grid = new char[MapDefinition.HEIGHT][MapDefinition.WIDTH];
    private Position cursor = new Position(1, 1);
    private EditorTool tool = EditorTool.DESTRUCTIBLE;
    private String message = "";

    /** Map kosong: tepi tembok, isi lantai. */
    public MapEditor() {
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            for (int x = 0; x < MapDefinition.WIDTH; x++) {
                if (isBorder(new Position(x, y))) {
                    grid[y][x] = '#';
                } else {
                    grid[y][x] = '.';
                }
            }
        }
    }

    /**
     * Buka map yang sudah ada untuk diedit. Hanya ukurannya yang dicek, supaya map yang
     * setengah jadi (mis. enemy belum 5) tetap bisa dibuka dan dilanjutkan.
     */
    public static MapEditor fromFile(Path path) throws IOException, MapValidationException {
        List<String> lines = Files.readAllLines(path);

        if (lines.size() != MapDefinition.HEIGHT) {
            throw new MapValidationException("Ukuran map harus 14 x 10");
        }
        for (String line : lines) {
            if (line.length() != MapDefinition.WIDTH) {
                throw new MapValidationException("Ukuran map harus 14 x 10");
            }
        }

        MapEditor editor = new MapEditor();
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            for (int x = 0; x < MapDefinition.WIDTH; x++) {
                editor.grid[y][x] = lines.get(y).charAt(x);
            }
        }
        return editor;
    }

    /** Geser kursor 1 tile. Di ujung map kursor diam saja. */
    public void moveCursor(Direction dir) {
        Position next = cursor.translate(dir);
        boolean inside = next.x() >= 0 && next.x() < MapDefinition.WIDTH
                && next.y() >= 0 && next.y() < MapDefinition.HEIGHT;
        if (inside) {
            cursor = next;
        }
    }

    /** Pilih alat. */
    public void selectTool(EditorTool tool) {
        this.tool = tool;
        this.message = "Alat: " + tool.label();
    }

    /** Taruh alat terpilih di posisi kursor, mengikuti aturan di komentar class. */
    public void placeSelected() {
        // a. Tepi map dikunci.
        if (isBorder(cursor)) {
            message = "Tepi map tidak bisa diubah";
            return;
        }

        // b. Player, Boss, Exit hanya boleh satu: yang lama dihapus dulu (dipindah).
        if (tool == EditorTool.PLAYER || tool == EditorTool.BOSS || tool == EditorTool.EXIT) {
            Position old = findSymbol(tool.symbol());
            if (old != null) {
                grid[old.y()][old.x()] = '.';
            }
        }

        // c. Enemy maksimal 5. Menaruh 'E' di atas 'E' yang sudah ada tetap boleh (tidak menambah).
        if (tool == EditorTool.ENEMY && count('E') >= MAX_ENEMIES && cellAtCursor() != 'E') {
            message = "Maksimal 5 enemy";
            return;
        }

        // d. Tulis simbolnya.
        grid[cursor.y()][cursor.x()] = tool.symbol();
        message = "";
    }

    /** Hapus isi sel di kursor (jadi lantai), kecuali di tepi. */
    public void erase() {
        if (isBorder(cursor)) {
            message = "Tepi map tidak bisa diubah";
            return;
        }
        grid[cursor.y()][cursor.x()] = '.';
        message = "";
    }

    /** Berapa kali simbol muncul di grid. Dipakai untuk batas Enemy dan HUD. */
    public int count(char symbol) {
        int total = 0;
        for (char[] row : grid) {
            for (char c : row) {
                if (c == symbol) {
                    total++;
                }
            }
        }
        return total;
    }

    /** Posisi pertama simbol di grid, atau null kalau tidak ada. */
    protected Position findSymbol(char symbol) {
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            for (int x = 0; x < MapDefinition.WIDTH; x++) {
                if (grid[y][x] == symbol) {
                    return new Position(x, y);
                }
            }
        }
        return null;
    }

    private char cellAtCursor() {
        return grid[cursor.y()][cursor.x()];
    }

    /** true kalau p di tepi map. */
    protected boolean isBorder(Position p) {
        return p.x() == 0 || p.y() == 0 || p.x() == MapDefinition.WIDTH - 1 || p.y() == MapDefinition.HEIGHT - 1;
    }

    /** Grid sebagai daftar baris teks (format file .map). */
    public List<String> toLines() {
        List<String> lines = new ArrayList<>();
        for (char[] row : grid) lines.add(new String(row));
        return lines;
    }

    /**
     * Cek validitas map tanpa menyimpan, memakai validator yang sama dengan file map.
     * @return pesan error, atau Optional.empty() kalau valid
     */
    public Optional<String> validate() {
        try {
            MapLoader.fromLines(toLines());
            message = "Map valid";
            return Optional.empty();
        } catch (MapValidationException e) {
            message = e.getMessage();
            return Optional.of(e.getMessage());
        }
    }

    /** MapDefinition untuk test-play langsung dari editor (sudah ikut divalidasi). */
    public MapDefinition build() throws MapValidationException {
        return MapLoader.fromLines(toLines());
    }

    /** Simpan map. Map yang tidak valid TIDAK ditulis ke file. */
    public void save(Path path) throws IOException, MapValidationException {
        build(); // melempar MapValidationException kalau tidak valid, jadi baris di bawah tidak jalan
        MapSerializer.save(toLines(), path);
        message = "Tersimpan: " + path.getFileName();
    }

    /** Salinan keadaan editor untuk renderer. Grid disalin supaya renderer tidak bisa mengubah aslinya. */
    public EditorSnapshot snapshot() {
        char[][] copy = new char[MapDefinition.HEIGHT][];
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            copy[y] = grid[y].clone();
        }
        return new EditorSnapshot(copy, cursor, tool, count('E'), message);
    }

    // --- getter ---
    public Position getCursor() { return cursor; }
    public EditorTool getTool() { return tool; }
    public String getMessage() { return message; }

    // setter internal untuk TODO yang butuh mengubah (dipakai di dalam class ini)
    protected char[][] rawGrid() { return grid; }
    protected void setCursor(Position p) { this.cursor = p; }
    protected void setMessage(String m) { this.message = m; }
}
