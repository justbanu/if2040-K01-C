package nangor.core.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Daftar map buatan pemain di folder config/custom/. Dipakai menu "Custom Map" untuk
 * memilih map yang pernah disimpan dari Map Maker.
 */
public class MapLibrary {

    public static final Path CUSTOM_DIR = Path.of("config", "custom");

    /**
     * Path file untuk nama map dari pemain, mis. "map ku!" -> config/custom/map_ku_.map.
     * Semua karakter selain huruf, angka, '-' dan '_' diganti '_', jadi nama seperti "../x"
     * tidak bisa menulis file di luar folder custom.
     */
    public static Path pathFor(String name) {
        String clean = (name == null) ? "" : name.replaceAll("[^A-Za-z0-9_-]", "_");
        if (clean.isEmpty()) {
            clean = "map";
        }
        return CUSTOM_DIR.resolve(clean + ".map");
    }

    /** Semua file *.map di folder custom, yang terakhir diubah paling atas. */
    public static List<Path> list() throws IOException {
        if (!Files.isDirectory(CUSTOM_DIR)) {
            return List.of(); // belum pernah menyimpan map
        }
        // try-with-resources: Files.list membuka folder, dan folder itu harus ditutup lagi.
        try (Stream<Path> files = Files.list(CUSTOM_DIR)) {
            return files
                    .filter(p -> p.toString().endsWith(".map"))
                    .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
                    .toList();
        }
    }

    /** Map custom terbaru, atau Optional.empty() kalau belum ada. */
    public static Optional<Path> latest() throws IOException {
        return list().stream().findFirst();
    }
}
