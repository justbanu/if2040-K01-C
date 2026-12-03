package nangor.core.map;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Tes TODO 12-16 (fromLines, MapSerializer, MapLibrary), tanpa JUnit. Jalankan dari ROOT repo:
 *   javac -d out $(find src -name '*.java')
 *   java -ea -cp out nangor.core.map.MapToolsTest
 * Flag -ea WAJIB, tanpa itu `assert` tidak dijalankan.
 */
public class MapToolsTest {

    public static void main(String[] args) throws Exception {
        Path original = Path.of("config", "green_garden.map");
        List<String> fileLines = Files.readAllLines(original);

        // 1. load -> toLines harus menghasilkan teks yang sama persis dengan file.
        MapDefinition map = MapLoader.load(original);
        assert MapSerializer.toLines(map).equals(fileLines) : "toLines harus sama dengan isi file";
        System.out.println("OK toLines sama dengan file asli");

        // 1b. Co-op: Player 2 spawn di sebelah Player 1, di tile walkable.
        nangor.core.Position p2 = map.getPlayer2Spawn();
        assert p2.manhattan(map.getPlayerSpawn()) == 1 && map.isWalkable(p2) : "spawn P2 salah: " + p2;
        System.out.println("OK spawn Player 2 = " + p2);

        // 2. fromLines memvalidasi seperti load.
        List<String> broken = new java.util.ArrayList<>(fileLines);
        broken.set(1, broken.get(1).replace('X', '.')); // hapus exit
        try {
            MapLoader.fromLines(broken);
            throw new AssertionError("map tanpa exit harus ditolak");
        } catch (MapValidationException e) {
            System.out.println("OK fromLines menolak: " + e.getMessage());
        }

        // 3. save lalu load lagi -> isi tetap sama (folder induk dibuat otomatis).
        Path tempDir = Files.createTempDirectory("maptools");
        Path saved = tempDir.resolve("sub").resolve("copy.map");
        MapSerializer.save(MapSerializer.toLines(map), saved);
        assert MapSerializer.toLines(MapLoader.load(saved)).equals(fileLines);
        System.out.println("OK save lalu load menghasilkan map yang sama");

        // 4. pathFor membersihkan nama berbahaya.
        assert MapLibrary.pathFor("mapku").equals(MapLibrary.CUSTOM_DIR.resolve("mapku.map"));
        assert MapLibrary.pathFor("map ku!").equals(MapLibrary.CUSTOM_DIR.resolve("map_ku_.map"));
        assert MapLibrary.pathFor("../../rahasia").getParent().equals(MapLibrary.CUSTOM_DIR) : "tidak boleh keluar folder";
        assert MapLibrary.pathFor("").equals(MapLibrary.CUSTOM_DIR.resolve("map.map"));
        System.out.println("OK pathFor aman");

        // 5. list() dan latest(): file yang terakhir disimpan harus paling atas.
        Path older = MapLibrary.pathFor("zz-test-lama");
        Path newer = MapLibrary.pathFor("zz-test-baru");
        try {
            MapSerializer.save(fileLines, older);
            MapSerializer.save(fileLines, newer);
            newer.toFile().setLastModified(older.toFile().lastModified() + 5000);
            List<Path> all = MapLibrary.list();
            assert all.contains(older) && all.contains(newer);
            assert all.indexOf(newer) < all.indexOf(older) : "yang terbaru harus lebih dulu";
            assert MapLibrary.latest().isPresent();
            System.out.println("OK list dan latest");
        } finally {
            Files.deleteIfExists(older); // hanya hapus file tes ini, file pemain lain tidak disentuh
            Files.deleteIfExists(newer);
        }

        System.out.println("Semua tes MAP TOOLS lulus.");
    }
}
