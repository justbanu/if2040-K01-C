package nangor.core;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

public final class Player extends Entity {
    static final int START_LIVES = 3, MAX_LIVES = 5;
    static final int START_CAPACITY = 1, MAX_CAPACITY = 3;
    static final int START_RANGE = 1, MAX_RANGE = 5;
    static final int MAX_SPEED_LEVEL = 2;
    static final long BASE_MOVE_MS = 300, RESPAWN_INVULNERABLE_MS = 1500;

    private static final AtomicLong NEXT_ID = new AtomicLong(1);

    int lives = START_LIVES, bombCapacity = START_CAPACITY, blastRange = START_RANGE, speedLevel;
    boolean remoteUnlocked;
    Direction direction = Direction.DOWN;
    BombType selected = BombType.NORMAL;
    long invulnerableUntil, nextMove;

    /** Waktu game terakhir (ms) yang diberikan engine lewat syncClock. */
    private long clock;
    /** true setelah kena damage dan masih hidup; engine memindahkan Player ke titik respawn. */
    private boolean awaitingRespawn;

    Player(long id, Position position) { super(id, position); }

    /** Dipakai package lain (enemy, tes): id dibuat otomatis, nyawa awal bisa diatur. */
    public Player(Position position, int lives) {
        this(NEXT_ID.getAndIncrement(), position);
        if (lives < 0) throw new IllegalArgumentException("Nyawa tidak boleh negatif");
        this.lives = lives;
    }

    // ---------- API publik untuk enemy dan package lain ----------

    public boolean isAlive() { return lives > 0; }

    public int getLives() { return lives; }

    /** Damage 1 dari enemy/serangan. Diabaikan kalau sudah mati atau sedang kebal. */
    public boolean takeDamage() { return takeHit(clock); }

    public boolean needsRespawn() { return awaitingRespawn; }

    // ---------- dipakai engine (package nangor.core) ----------

    void syncClock(long now) { clock = now; }

    long moveInterval() { return BASE_MOVE_MS * 2 / (2 + speedLevel); }

    double speed() { return 1 + 0.5 * speedLevel; }

    boolean canMove(long now) { return now >= nextMove; }

    void face(Direction direction) { this.direction = Objects.requireNonNull(direction); }

    void moveTo(Position next, long now) {
        position = Objects.requireNonNull(next);
        nextMove = now + moveInterval();
    }

    boolean invulnerable(long now) { return now < invulnerableUntil; }

    boolean takeHit(long now) {
        if (!isAlive() || invulnerable(now)) return false;
        lives--;
        awaitingRespawn = isAlive();
        return true;
    }

    void respawn(Position at, long now) {
        position = Objects.requireNonNull(at);
        invulnerableUntil = now + RESPAWN_INVULNERABLE_MS;
        nextMove = now;
        awaitingRespawn = false;
    }

    boolean canSelect(BombType type) { return type != BombType.REMOTE || remoteUnlocked; }

    boolean select(BombType type) {
        if (!canSelect(type)) return false;
        selected = type;
        return true;
    }

    void collect(PowerUpType type) {
        Objects.requireNonNull(type);
        switch (type) {
            case BOMB_UP -> bombCapacity = Math.min(MAX_CAPACITY, bombCapacity + 1);
            case FIRE_UP -> blastRange = Math.min(MAX_RANGE, blastRange + 1);
            case SPEED_UP -> speedLevel = Math.min(MAX_SPEED_LEVEL, speedLevel + 1);
            case REMOTE -> remoteUnlocked = true;
            case HEART -> lives = Math.min(MAX_LIVES, lives + 1);
        }
    }
}
