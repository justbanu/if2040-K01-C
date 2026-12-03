package nangor.core.enemy;

import nangor.core.Direction;
import nangor.core.Player;
import nangor.core.Position;
import nangor.core.map.MapDefinition;

import java.util.List;

public abstract class Enemy {

    private Position position;
    private int health;
    private final double speed;
    private final int scoreValue;
    private boolean active = true;

    protected Enemy(Position position, int health, double speed, int scoreValue) {
        this.position = position;
        this.health = health;
        this.speed = speed;
        this.scoreValue = scoreValue;
    }

    public Position getPosition() { return position; }
    protected void setPosition(Position position) { this.position = position; }
    public int getHealth() { return health; }
    protected void setHealth(int health) { this.health = health; }
    public double getSpeed() { return speed; }
    public int getScoreValue() { return scoreValue; }
    public boolean isActive() { return active; }
    protected void setActive(boolean active) { this.active = active; }

    public boolean isAlive() { return active && health > 0; }

    public void takeDamage(int amount) {
        if (!isAlive()) {
            return; 
        }
        health = health - amount;
        if (health <= 0) {
            health = 0;
            active = false;
        }
    }

    // contact damage ke semua Player (co-op: bisa 2 Player) yang satu tile dengan musuh
    public void checkContact(List<Player> players) {
        for (Player player : players) {
            if (isAlive() && player.isAlive() && position.equals(player.getPosition())) {
                player.takeDamage();
            }
        }
    }

    /** Player hidup yang paling dekat (Manhattan), atau null kalau semua Player sudah mati. */
    protected Player nearestAlive(List<Player> players) {
        Player nearest = null;
        for (Player player : players) {
            if (!player.isAlive()) {
                continue;
            }
            if (nearest == null || position.manhattan(player.getPosition()) < position.manhattan(nearest.getPosition())) {
                nearest = player;
            }
        }
        return nearest;
    }

    /** Geser 1 tile ke arah dir kalau tile itu bisa dilewati. */
    protected boolean tryMove(Direction dir, MapDefinition map) {
        Position target = position.translate(dir);
        if (map.isWalkable(target)) {
            position = target;
            return true;
        }
        return false;
    }

    /**
     * Melangkah 1 tile MENDEKATI target
     * Coba dulu sumbu yang jaraknya lebih jauh; kalau terhalang, coba sumbu lainnya.
     *
     * @return true kalau berhasil melangkah
     */
    protected boolean stepToward(Position target, MapDefinition map) {
        int dx = target.x() - position.x();
        int dy = target.y() - position.y();
        if (dx == 0 && dy == 0) {
            return false; // sudah sampai
        }

        // Arah kandidat di tiap sumbu (null kalau di sumbu itu sudah sejajar).
        Direction horizontal = null;
        if (dx > 0) horizontal = Direction.RIGHT;
        if (dx < 0) horizontal = Direction.LEFT;

        Direction vertical = null;
        if (dy > 0) vertical = Direction.DOWN;
        if (dy < 0) vertical = Direction.UP;

        // Urutkan: sumbu dengan selisih lebih besar dicoba duluan.
        Direction first;
        Direction second;
        if (Math.abs(dx) >= Math.abs(dy)) {
            first = horizontal;
            second = vertical;
        } else {
            first = vertical;
            second = horizontal;
        }

        if (first != null && tryMove(first, map)) {
            return true;
        }
        if (second != null && tryMove(second, map)) {
            return true;
        }
        return false; // dua arah sama-sama terhalang
    }

    /** @param players semua Player (1 untuk single player, 2 untuk co-op) */
    public abstract void update(double dt, MapDefinition map, List<Player> players);
}
