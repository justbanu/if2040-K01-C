package nangor.core.entity;

import nangor.core.bomb.BombType;
import nangor.core.map.Direction;
import nangor.core.map.Position;
import nangor.core.map.PowerUpType;

/** Deeper (atau pemain kedua pada co-op). Semua batas atribut dijaga di sini. */
public final class Player extends Entity {
    public static final int START_LIVES = 3;
    public static final int MAX_LIVES = 5;
    public static final int MAX_CAPACITY = 3;
    public static final int MAX_RANGE = 5;
    public static final int MAX_SPEED_LEVEL = 2;
    public static final long INVULNERABLE_MILLIS = 1500;
    public static final long SHIELD_MILLIS = 2000;
    public static final long SHIELD_COOLDOWN_MILLIS = 12_000;
    private static final long BASE_MOVE_MILLIS = 300;

    private int lives = START_LIVES;
    private int bombCapacity = 1;
    private int blastRange = 1;
    private int speedLevel;
    private boolean remoteUnlocked;
    private Direction direction = Direction.DOWN;
    private BombType selected = BombType.NORMAL;
    private long invulnerableUntil;
    private long shieldUntil;
    private long nextShield;
    private long nextMove;
    private long shieldCooldownMillis = SHIELD_COOLDOWN_MILLIS;

    public Player(long id, Position spawn) {
        super(id, spawn);
    }

    public boolean alive() { return lives > 0; }
    public int lives() { return lives; }
    public int bombCapacity() { return bombCapacity; }
    public int blastRange() { return blastRange; }
    public double speed() { return 1 + 0.5 * speedLevel; }
    public boolean remoteUnlocked() { return remoteUnlocked; }
    public Direction direction() { return direction; }
    public BombType selected() { return selected; }
    public long moveInterval() { return BASE_MOVE_MILLIS * 2 / (2 + speedLevel); }

    public boolean invulnerable(long now) { return now < invulnerableUntil || now < shieldUntil; }
    /** Perisai sedang aktif (berbeda dari kebal setelah terkena damage). */
    public boolean shielded(long now) { return now < shieldUntil; }
    public boolean canMove(long now) { return now >= nextMove; }
    public void face(Direction next) { direction = next; }
    public void startMoveCooldown(long now) { nextMove = now + moveInterval(); }

    /** @return false bila Remote Bomb dipilih sebelum detonator diperoleh */
    public boolean select(BombType type) {
        if (type == BombType.REMOTE && !remoteUnlocked) {
            return false;
        }
        selected = type;
        return true;
    }

    /** Mengurangi satu nyawa kecuali mati atau kebal. */
    public boolean loseLife(long now) {
        if (!alive() || invulnerable(now)) {
            return false;
        }
        lives--;
        return true;
    }

    public void respawnAt(Position tile, long now) {
        moveTo(tile);
        invulnerableUntil = now + INVULNERABLE_MILLIS;
        nextMove = now;
    }

    /** Bonus kreativitas: perisai singkat dengan cooldown. */
    public boolean activateShield(long now) {
        if (now < nextShield) {
            return false;
        }
        shieldUntil = now + SHIELD_MILLIS;
        nextShield = now + shieldCooldownMillis;
        return true;
    }

    public long shieldCooldownMillis() { return shieldCooldownMillis; }

    /** Mode PvP memakai cooldown yang berbeda. */
    public void setShieldCooldownMillis(long millis) { shieldCooldownMillis = millis; }

    /** Perisai memblokir ledakan: sisa cooldown dipangkas menjadi paling lama {@code maxMillis}. */
    public void shortenShieldCooldown(long now, long maxMillis) {
        nextShield = Math.min(nextShield, now + maxMillis);
    }

    /** Mode PvP memulai dengan kapasitas penuh. */
    public void setBombCapacity(int capacity) { bombCapacity = Math.min(MAX_CAPACITY, capacity); }

    public long shieldCooldown(long now) { return Math.max(0, nextShield - now); }

    /** Apakah power-up ini sudah tidak menambah apa pun bagi player. */
    public boolean maxed(PowerUpType type) {
        return switch (type) {
            case BOMB_UP -> bombCapacity >= MAX_CAPACITY;
            case FIRE_UP -> blastRange >= MAX_RANGE;
            case SPEED_UP -> speedLevel >= MAX_SPEED_LEVEL;
            case REMOTE -> remoteUnlocked;
            case HEART -> lives >= MAX_LIVES;
        };
    }

    /** Efek bertahan walau player kehilangan nyawa. */
    public void collect(PowerUpType type) {
        switch (type) {
            case BOMB_UP -> bombCapacity = Math.min(MAX_CAPACITY, bombCapacity + 1);
            case FIRE_UP -> blastRange = Math.min(MAX_RANGE, blastRange + 1);
            case SPEED_UP -> speedLevel = Math.min(MAX_SPEED_LEVEL, speedLevel + 1);
            case REMOTE -> remoteUnlocked = true;
            case HEART -> lives = Math.min(MAX_LIVES, lives + 1);
        }
    }
}
