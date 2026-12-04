package nangor.core.score;

/** Satu-satunya tempat nilai skor F08.1. */
public final class ScoreCalculator {
    public static final int NORMAL_ENEMY = 100;
    public static final int BOSS = 500;
    public static final int PER_LIFE = 100;
    public static final int PER_SECOND = 10;

    private ScoreCalculator() { }

    /** Bonus ini hanya boleh diberikan saat state menjadi WIN. */
    public static int winBonus(int lives, int secondsLeft) {
        if (lives < 0 || secondsLeft < 0) {
            throw new IllegalArgumentException("Nyawa dan waktu tidak boleh negatif");
        }
        return lives * PER_LIFE + secondsLeft * PER_SECOND;
    }
}
