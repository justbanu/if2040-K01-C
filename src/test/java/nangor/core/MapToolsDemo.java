package nangor.core;

import nangor.core.map.MapSerializer;
import nangor.core.map.generator.Difficulty;
import nangor.core.map.generator.GeneratedMap;
import nangor.core.map.generator.RandomMapGenerator;

import java.nio.file.Path;

/**
 * Alat bantu lihat hasil generator di terminal (tanpa menunggu game utama).
 * Jalankan dari ROOT repo:   javac -d out $(find src -name '*.java')   lalu   java -cp out nangor.core.MapToolsDemo
 * Coba seed yang sama dua kali: hasilnya harus identik. Hanya alat bantu, tidak wajib di-commit.
 */
public class MapToolsDemo {
    public static void main(String[] args) throws Exception {
        RandomMapGenerator gen = new RandomMapGenerator();
        for (Difficulty d : Difficulty.values()) {
            GeneratedMap g = gen.generate(12345L, d);
            System.out.println("=== " + d + " seed=" + g.seed() + " percobaan=" + g.attempts() + " ===");
            MapSerializer.toLines(g.map()).forEach(System.out::println);
        }
        GeneratedMap a = gen.generate(777L, Difficulty.NORMAL);
        GeneratedMap b = gen.generate(777L, Difficulty.NORMAL);
        System.out.println("Seed sama -> map sama? " + MapSerializer.toLines(a.map()).equals(MapSerializer.toLines(b.map())));
        MapSerializer.save(MapSerializer.toLines(a.map()), Path.of("config", "custom", "demo-random.map"));
        System.out.println("Tersimpan di config/custom/demo-random.map");
    }
}
