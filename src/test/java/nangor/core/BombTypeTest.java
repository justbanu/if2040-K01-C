package nangor.core;

public final class BombTypeTest {
    public static void main(String[] args) {
        check(BombType.NORMAL, 3_999, false);
        check(BombType.NORMAL, 4_000, true);
        check(BombType.PUMPED, 5_499, false);
        check(BombType.PUMPED, 5_500, true);
        check(BombType.REMOTE, 60_000, false);

        System.out.println("BombTypeTest: semua aturan fuse lulus");
    }

    private static void check(BombType type, long now, boolean expected) {
        if (type.isFuseDue(1_000, now) != expected) {
            throw new AssertionError(type + " salah pada waktu " + now);
        }
    }
}


/*
Semua skenario menganggap bom dipasang pada 1_000 ms. Tes sebelum dan tepat 
saat fuse habis bisa menangkap kesalahan kecil seperti memakai > padahal harus >=.
*/