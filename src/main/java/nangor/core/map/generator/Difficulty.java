package nangor.core.map.generator;

/** Tingkat kesulitan map acak: kepadatan block, porsi Reinforced, dan jarak awal minimal enemy. */
public enum Difficulty {
    EASY("mudah", 0.22, 0.03, 7),
    NORMAL("normal", 0.30, 0.08, 6),
    HARD("sulit", 0.40, 0.14, 5);

    private final String label;
    final double blockDensity;
    final double reinforcedRatio;
    final int minEnemyDistance;

    Difficulty(String label, double blockDensity, double reinforcedRatio, int minEnemyDistance) {
        this.label = label;
        this.blockDensity = blockDensity;
        this.reinforcedRatio = reinforcedRatio;
        this.minEnemyDistance = minEnemyDistance;
    }

    public String label() { return label; }

    /** @throws IllegalArgumentException bila bukan mudah, normal, atau sulit */
    public static Difficulty parse(String text) {
        for (Difficulty difficulty : values()) {
            if (difficulty.label.equalsIgnoreCase(text)) {
                return difficulty;
            }
        }
        throw new IllegalArgumentException("Kesulitan harus mudah, normal, atau sulit: " + text);
    }

    @Override
    public String toString() { return label; }
}
