package nangor.core.enemy;

import nangor.core.Position;

import java.util.List;
import java.util.Set;

public class GreenGardenConfig {

    /** Enemy nomor 3 dan 4 bertipe CHASE, sisanya PATROL (bebas diubah, total tetap 5). */
    public static final Set<Integer> CHASE_INDEXES = Set.of(3, 4);

    /** Rute patrol (minimal 2 titik) untuk enemy nomor 0..4. */
    public static List<Position> routeFor(int enemyIndex) {
        switch (enemyIndex) {
            case 0 -> { // baris 3, bolak-balik ke kiri
                return List.of(new Position(9, 3), new Position(7, 3));
            }
            case 1 -> { // kolom 11, naik-turun
                return List.of(new Position(11, 4), new Position(11, 7));
            }
            case 2 -> { // baris 6, kiri-kanan
                return List.of(new Position(1, 6), new Position(3, 6));
            }
            case 3 -> { // baris 8, kiri bawah
                return List.of(new Position(1, 8), new Position(5, 8));
            }
            case 4 -> { // baris 8, kanan bawah
                return List.of(new Position(12, 8), new Position(8, 8));
            }
            default -> throw new IllegalArgumentException("Enemy nomor " + enemyIndex + " tidak ada (harus 0..4)");
        }
    }
}
