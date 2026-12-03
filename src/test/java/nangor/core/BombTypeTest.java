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
        Player player = new Player(1, new Position(2, 3));
        Bomb bomb = type.create(2, player, 1_000);
        if (bomb.due(now) != expected) {
            throw new AssertionError(type + " salah pada waktu " + now);
        }
    }
}
