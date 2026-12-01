package nangor.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.core.map.MapValidationException;

/**
 * Data peta yang sedang diedit, tanpa Swing sehingga mudah dites. Validasi memakai {@link MapLoader} yang sama
 * dengan game, jadi editor dan game tidak mungkin berbeda pendapat tentang map yang valid.
 */
public final class MapEditorModel {
    public static final int W = MapDefinition.WIDTH;
    public static final int H = MapDefinition.HEIGHT;
    public static final String PALETTE = "#DR.PEBX";
    private static final String UNIQUE = "PBX"; // hanya boleh satu di map

    private final char[][] grid = new char[H][W];

    public MapEditorModel() { reset(); }

    /** Peta awal yang sudah valid: tembok keliling, 1 P, 1 B, 1 X, 5 E, dan beberapa D. */
    public void reset() {
        clear();
        grid[1][1] = 'P';
        grid[1][12] = 'X';
        grid[7][10] = 'B';
        grid[1][4] = 'D';
        grid[3][6] = 'D';
        grid[5][8] = 'D';
        int[][] enemies = {{3, 3}, {5, 11}, {6, 2}, {8, 8}, {8, 12}};
        for (int[] e : enemies) grid[e[0]][e[1]] = 'E';
    }

    /** Map kosong: hanya tembok keliling. */
    public void clear() {
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) grid[y][x] = (y == 0 || x == 0 || y == H - 1 || x == W - 1) ? '#' : '.';
        }
    }

    public char get(int x, int y) { return grid[y][x]; }

    /** Mengecat satu kotak. P/B/X yang lama dipindahkan (jadi lantai). Di luar grid diabaikan. */
    public void paint(int x, int y, char brush) {
        if (PALETTE.indexOf(brush) < 0) throw new IllegalArgumentException("simbol tidak dikenal: " + brush);
        if (x < 0 || y < 0 || x >= W || y >= H) return;
        if (UNIQUE.indexOf(brush) >= 0) {
            for (char[] row : grid) {
                for (int i = 0; i < row.length; i++) if (row[i] == brush) row[i] = '.';
            }
        }
        grid[y][x] = brush;
    }

    public int count(char symbol) {
        int n = 0;
        for (char[] row : grid) for (char c : row) if (c == symbol) n++;
        return n;
    }

    public List<String> toLines() {
        List<String> lines = new ArrayList<>();
        for (char[] row : grid) lines.add(new String(row));
        return lines;
    }

    /** Memuat 10 baris x 14 karakter; simbol di luar palet ditolak dan grid lama tidak berubah. */
    public void load(List<String> lines) throws IOException {
        List<String> rows = lines.stream().filter(l -> !l.isBlank()).map(String::stripTrailing).toList();
        if (rows.size() != H) throw new IOException("jumlah baris harus " + H + ", ditemukan " + rows.size());
        char[][] next = new char[H][];
        for (int y = 0; y < H; y++) {
            String row = rows.get(y);
            if (row.length() != W) throw new IOException("lebar baris " + (y + 1) + " harus " + W + ", ditemukan " + row.length());
            for (char c : row.toCharArray()) {
                if (PALETTE.indexOf(c) < 0) throw new IOException("simbol '" + c + "' tidak ada di palet (baris " + (y + 1) + ")");
            }
            next[y] = row.toCharArray();
        }
        for (int y = 0; y < H; y++) grid[y] = next[y];
    }

    public void load(Path file) throws IOException { load(Files.readAllLines(file)); }

    /** Kosong = valid. Jika tidak, berisi pesan dari validator game. */
    public Optional<String> validate() {
        Path tmp = null;
        try {
            tmp = Files.createTempFile("nangor-map", ".map");
            Files.write(tmp, toLines());
            MapLoader.load(tmp);
            return Optional.empty();
        } catch (MapValidationException e) {
            return Optional.of(e.getMessage());
        } catch (IOException e) {
            return Optional.of("Gagal memeriksa map: " + e.getMessage());
        } finally {
            if (tmp != null) try { Files.deleteIfExists(tmp); } catch (IOException ignored) { }
        }
    }

    /** Menyimpan hanya jika valid. @return pesan masalah, atau kosong bila berhasil. */
    public Optional<String> save(Path file) throws IOException {
        Optional<String> problem = validate();
        if (problem.isPresent()) return problem;
        Path dir = file.toAbsolutePath().getParent();
        if (dir != null) Files.createDirectories(dir);
        Files.write(file, toLines());
        return Optional.empty();
    }
}
