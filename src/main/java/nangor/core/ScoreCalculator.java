package nangor.core;

public final class ScoreCalculator {
    public static final int NORMAL_ENEMY = 100;
    public static final int BOSS = 500;
    public static final int SPLIT_BOSS = 250; // Cerberus dan Altair
    public static final int PER_LIFE = 100;
    public static final int PER_SECOND = 10;

    private ScoreCalculator() {}

    public static int forNormalEnemy() { return NORMAL_ENEMY; }

    public static int forBoss(boolean splitBoss) { return splitBoss ? SPLIT_BOSS : BOSS; }

    public static int lifeBonus(int lives) {
        requireNonNegative(lives, "lives");
        return lives * PER_LIFE;
    }

    public static int timeBonus(int secondsLeft) {
        requireNonNegative(secondsLeft, "secondsLeft");
        return secondsLeft * PER_SECOND;
    }

    /** Bonus ini hanya boleh diberikan engine saat state menjadi WIN. */
    public static int winBonus(int lives, int secondsLeft) { return lifeBonus(lives) + timeBonus(secondsLeft); }

    private static void requireNonNegative(int value, String name) {
        if (value < 0) throw new IllegalArgumentException(name + " tidak boleh negatif: " + value);
    }
}
