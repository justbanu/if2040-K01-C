package nangor.core;

public final class BlockTest {
    public static void main(String[] args) {
        for (BombType bomb : BombType.values()) {
            check(Block.INDESTRUCTIBLE, bomb, false);
            check(Block.DESTRUCTIBLE, bomb, true);
        }

        check(Block.REINFORCED, BombType.NORMAL, false);
        check(Block.REINFORCED, BombType.PUMPED, true);
        check(Block.REINFORCED, BombType.REMOTE, false);

        System.out.println("BlockTest: semua aturan blok lulus");
    }

    private static void check(Block block, BombType bomb, boolean expected) {
        boolean actual = block.destroyedBy(bomb);
        if (actual != expected) {
            throw new AssertionError(block + " + " + bomb
                    + ": seharusnya " + expected + ", hasilnya " + actual);
        }
    }
}

/* 
BombType.values() mengambil semua jenis bom. check membandingkan hasil asli dari destroyedBy dengan hasil yang diharapkan.
 Misalnya, REINFORCED kena NORMAL harus false. Kalau ada yang salah mengubah aturan dan hasilnya jadi true, tes langsung gagal
  dan menyebut kombinasi yang salah
*/