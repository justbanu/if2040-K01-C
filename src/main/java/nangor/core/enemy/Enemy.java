package nangor.core.enemy;

import nangor.core.entity.Entity;
import nangor.core.map.Position;

/** Induk Normal Enemy dan Boss. Engine memperlakukan semuanya secara polimorfik. */
public abstract class Enemy extends Entity {
    private final int maxHealth;
    private final int scoreValue;
    private int health;

    protected Enemy(long id, Position spawn, int maxHealth, int scoreValue) {
        super(id, spawn);
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.scoreValue = scoreValue;
    }

    /** Satu langkah perilaku pada waktu permainan {@code now}. */
    public abstract void update(long now);

    public abstract String name();
    /** Simbol pada map (F07.2). */
    public abstract char symbol();
    public abstract String behavior();

    /** Apakah explosion saat ini dapat melukai enemy. */
    public boolean vulnerable(long now) { return alive(); }

    /** Hazard yang sedang aktif milik enemy ini; default tidak ada. */
    public void strike() { }

    public final int health() { return health; }
    public final int maxHealth() { return maxHealth; }
    public final int scoreValue() { return scoreValue; }
    public final boolean alive() { return health > 0; }

    public final void damage(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Damage tidak boleh negatif");
        }
        health = Math.max(0, health - amount);
    }
}
