package nangor.core.map.generator;

import nangor.core.map.MapDefinition;

/**
 * Hasil generator. Seed disimpan supaya Restart memuat map yang SAMA (F00.4) dan supaya
 * pemain bisa membagikan seed. SUDAH JADI.
 *
 * @param map map valid
 * @param seed seed yang menghasilkan map ini
 * @param difficulty tingkat kesulitan yang dipakai
 * @param attempts berapa kali mencoba sampai valid (untuk log / debug)
 */
public record GeneratedMap(MapDefinition map, long seed, Difficulty difficulty, int attempts) {
}
