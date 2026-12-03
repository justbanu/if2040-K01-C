package nangor.core.map.editor;

import nangor.core.Direction;
import nangor.core.Position;
import nangor.core.map.MapLoader;
import nangor.core.map.MapSerializer;
import nangor.core.map.MapValidationException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Tes TODO 1-11 (MapEditor), tanpa JUnit. Jalankan dari ROOT repo:
 *   javac -d out $(find src -name '*.java')
 *   java -ea -cp out nangor.core.map.editor.MapEditorTest
 */
public class MapEditorTest {

    public static void main(String[] args) throws Exception {
        // 1. Map kosong: tepi tembok, dalam lantai, belum valid.
        MapEditor ed = new MapEditor();
        assert ed.toLines().get(0).equals("##############");
        assert ed.toLines().get(1).equals("#............#");
        assert ed.validate().isPresent() : "map kosong belum valid";

        // 2. Kursor tidak keluar map.
        ed.moveCursor(Direction.UP);
        ed.moveCursor(Direction.UP);
        assert ed.getCursor().equals(new Position(1, 0));
        ed.selectTool(EditorTool.WALL);
        ed.placeSelected();
        assert ed.getMessage().equals("Tepi map tidak bisa diubah");

        // 3. Player hanya satu: menaruh lagi memindahkan yang lama.
        place(ed, EditorTool.PLAYER, 1, 1);
        place(ed, EditorTool.PLAYER, 2, 1);
        assert ed.count('P') == 1 && ed.toLines().get(1).charAt(2) == 'P';

        // 4. Enemy maksimal 5.
        for (int x = 2; x <= 7; x++) {
            place(ed, EditorTool.ENEMY, x, 5);
        }
        assert ed.count('E') == 5 : "enemy ke-6 harus ditolak";
        assert ed.getMessage().equals("Maksimal 5 enemy");

        // 5. Lengkapi boss + exit -> valid, lalu build() berhasil.
        place(ed, EditorTool.BOSS, 10, 7);
        place(ed, EditorTool.EXIT, 12, 1);
        assert ed.validate().isEmpty() : "harusnya valid: " + ed.getMessage();
        assert ed.build().getBossSpawn().equals(new Position(10, 7));

        // 6. Erase.
        setCursor(ed, 6, 5); // enemy ke-5 (yang di x=7 tadi ditolak)
        ed.erase();
        assert ed.count('E') == 4;
        assert ed.validate().isPresent() : "4 enemy tidak valid";

        // 7. Save map tidak valid -> file tidak boleh dibuat.
        Path dir = Files.createTempDirectory("editor");
        Path bad = dir.resolve("bad.map");
        try {
            ed.save(bad);
            throw new AssertionError("map tidak valid tidak boleh tersimpan");
        } catch (MapValidationException e) {
            assert !Files.exists(bad);
        }

        // 8. Save map valid, buka lagi dengan fromFile -> isi sama.
        place(ed, EditorTool.ENEMY, 6, 5);
        Path good = dir.resolve("good.map");
        ed.save(good);
        assert ed.getMessage().equals("Tersimpan: good.map");
        assert MapEditor.fromFile(good).toLines().equals(ed.toLines());
        assert MapSerializer.toLines(MapLoader.load(good)).equals(ed.toLines());

        // 9. Snapshot adalah salinan: mengubahnya tidak mengubah editor.
        EditorSnapshot snap = ed.snapshot();
        snap.grid()[1][1] = 'Z';
        assert ed.toLines().get(1).charAt(1) != 'Z';
        assert snap.enemyCount() == 5;

        // 10. fromFile membuka map setengah jadi, tapi menolak ukuran salah.
        Path half = dir.resolve("half.map");
        Files.write(half, new MapEditor().toLines());
        assert MapEditor.fromFile(half).count('E') == 0;
        Files.write(half, List.of("###"));
        try {
            MapEditor.fromFile(half);
            throw new AssertionError("ukuran salah harus ditolak");
        } catch (MapValidationException expected) {
            // benar
        }

        System.out.println("Semua tes MAP EDITOR lulus.");
    }

    /** Pindahkan kursor ke (x, y) lewat moveCursor, lalu taruh alat. */
    private static void place(MapEditor ed, EditorTool tool, int x, int y) {
        setCursor(ed, x, y);
        ed.selectTool(tool);
        ed.placeSelected();
    }

    private static void setCursor(MapEditor ed, int x, int y) {
        while (ed.getCursor().x() < x) ed.moveCursor(Direction.RIGHT);
        while (ed.getCursor().x() > x) ed.moveCursor(Direction.LEFT);
        while (ed.getCursor().y() < y) ed.moveCursor(Direction.DOWN);
        while (ed.getCursor().y() > y) ed.moveCursor(Direction.UP);
    }
}
