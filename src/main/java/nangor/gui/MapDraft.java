package nangor.gui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.core.map.MapValidationException;

public final class MapDraft {
    public record Memento(List<String> rows) {
        public Memento { rows = List.copyOf(rows); }
    }
    private final ArrayDeque<Memento> undo = new ArrayDeque<>();
    private List<String> rows;

    public MapDraft(MapDefinition map) { rows = map.editableRows(); }
    public List<String> rows() { return rows; }
    public boolean canUndo() { return !undo.isEmpty(); }

    public void paint(int x, int y, char tile) {
        if (x <= 0 || y <= 0 || x >= MapDefinition.WIDTH - 1 || y >= MapDefinition.HEIGHT - 1)
            throw new IllegalArgumentException("Batas arena tetap berupa dinding");
        if ("#.DRPEBX+fsrh".indexOf(tile) < 0) throw new IllegalArgumentException("Tile tidak dikenal");
        if (rows.get(y).charAt(x) == tile) return;
        remember();
        List<String> changed = new ArrayList<>(rows);
        char[] row = changed.get(y).toCharArray(); row[x] = tile; changed.set(y, new String(row));
        rows = List.copyOf(changed);
    }

    /** Mengganti seluruh isi (mis. map acak); tetap dapat dibatalkan. */
    public void replace(MapDefinition map) {
        remember();
        rows = map.editableRows();
    }

    private void remember() {
        undo.push(new Memento(rows));
        // shortcut: undo retains 100 edits, increase for longer editing sessions.
        if (undo.size() > 100) undo.removeLast();
    }

    public void undo() { if (!undo.isEmpty()) rows = undo.pop().rows(); }
    public MapDefinition validate() throws MapValidationException { return MapLoader.custom(rows); }

    public void save(Path destination) throws IOException, MapValidationException {
        validate();
        Path target = destination.toAbsolutePath();
        Path temporary = Files.createTempFile(target.getParent(), ".nangor-map-", ".tmp");
        try {
            Files.writeString(temporary, String.join("\n", rows) + "\n", StandardCharsets.UTF_8);
            try { Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporary); }
    }

    public static MapDraft load(Path source) throws IOException, MapValidationException {
        if (Files.size(source) > 4096) throw new IOException("File map terlalu besar (maksimal 4 KB)");
        return new MapDraft(MapLoader.custom(Files.readAllLines(source, StandardCharsets.UTF_8)));
    }
}
