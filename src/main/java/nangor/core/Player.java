package nangor.core;

final class Player extends Entity {
    static final int START_LIVES = 3, MAX_LIVES = 5;
    static final int START_CAPACITY = 1, MAX_CAPACITY = 3;
    static final int START_RANGE = 1, MAX_RANGE = 5;
    static final int MAX_SPEED_LEVEL = 2;
    static final long BASE_MOVE_MS = 300, RESPAWN_INVULNERABLE_MS = 1500;

    int lives = START_LIVES, bombCapacity = START_CAPACITY, blastRange = START_RANGE, speedLevel;
    boolean remoteUnlocked;
    Direction direction = Direction.DOWN;
    BombType selected = BombType.NORMAL;
    long invulnerableUntil, nextMove;

    Player(long id, Position position) { super(id, position); }

    long moveInterval() { return BASE_MOVE_MS * 2 / (2 + speedLevel); }

    double speed() { return 1 + 0.5 * speedLevel; }

    boolean canMove(long now) { return now >= nextMove; }

    void face(Direction direction) { this.direction = java.util.Objects.requireNonNull(direction); }

    void moveTo(Position next, long now) {
        position = java.util.Objects.requireNonNull(next);
        nextMove = now + moveInterval();
    }
  
    boolean alive() { return lives > 0; }

    boolean invulnerable(long now) { return now < invulnerableUntil; }

    boolean takeHit(long now) {
        if (!alive() || invulnerable(now)) return false;
        lives--;
        return true;
    }

    void respawn(Position at, long now) {
        position = java.util.Objects.requireNonNull(at);
        invulnerableUntil = now + RESPAWN_INVULNERABLE_MS;
        nextMove = now;
    }

    boolean canSelect(BombType type) { return type != BombType.REMOTE || remoteUnlocked; }

    boolean select(BombType type) {
        if (!canSelect(type)) return false;
        selected = type;
        return true;
    }

    void collect(PowerUpType type) {
        java.util.Objects.requireNonNull(type);
        switch (type) {
            case BOMB_UP -> bombCapacity = Math.min(MAX_CAPACITY, bombCapacity + 1);
            case FIRE_UP -> blastRange = Math.min(MAX_RANGE, blastRange + 1);
            case SPEED_UP -> speedLevel = Math.min(MAX_SPEED_LEVEL, speedLevel + 1);
            case REMOTE -> remoteUnlocked = true;
            case HEART -> lives = Math.min(MAX_LIVES, lives + 1);
        }
    }
}
