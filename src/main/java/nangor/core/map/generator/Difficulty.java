package nangor.core.map.generator;

/**
 * Tingkat kesulitan map random. Nilai-nilainya parameter generator; ubah sesuai hasil uji main.
 * SUDAH JADI.
 *
 * blockDensity     : peluang sebuah tile lantai bebas diisi block (D atau R)
 * reinforcedRatio  : dari block yang dibuat, porsi yang jadi R (Reinforced)
 * minEnemyDistance : jarak jalur minimal enemy dari Player saat spawn (supaya tidak langsung kena)
 * chaseCount       : berapa dari 5 enemy yang bertipe CHASE
 */
public enum Difficulty {
    EASY(0.22, 0.03, 7, 1),
    NORMAL(0.30, 0.06, 6, 2),
    HARD(0.38, 0.10, 5, 3);

    private final double blockDensity;
    private final double reinforcedRatio;
    private final int minEnemyDistance;
    private final int chaseCount;

    Difficulty(double blockDensity, double reinforcedRatio, int minEnemyDistance, int chaseCount) {
        this.blockDensity = blockDensity;
        this.reinforcedRatio = reinforcedRatio;
        this.minEnemyDistance = minEnemyDistance;
        this.chaseCount = chaseCount;
    }

    public double blockDensity() { return blockDensity; }
    public double reinforcedRatio() { return reinforcedRatio; }
    public int minEnemyDistance() { return minEnemyDistance; }
    public int chaseCount() { return chaseCount; }
}
