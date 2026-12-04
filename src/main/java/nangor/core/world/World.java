package nangor.core.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;
import nangor.core.bomb.Bomb;
import nangor.core.bomb.Explosion;
import nangor.core.enemy.Draco;
import nangor.core.enemy.Enemy;
import nangor.core.entity.EntityStore;
import nangor.core.entity.Player;
import nangor.core.map.Block;
import nangor.core.map.MapDefinition;
import nangor.core.map.Position;
import nangor.core.map.PowerUpType;

/** Atribut F00.1 untuk satu sesi permainan, beserta query atasnya. Aturan ada di paket rules. */
public final class World {
    public static final long TIME_LIMIT_MILLIS = 300_000;

    private final MapDefinition map;
    private final RandomGenerator random;
    private final List<Player> players = new ArrayList<>();
    private final EntityStore<Enemy> enemies = new EntityStore<>();
    private final EntityStore<Bomb> bombs = new EntityStore<>();
    private final EntityStore<Explosion> explosions = new EntityStore<>();
    private final Map<Position, Block> blocks = new LinkedHashMap<>();
    private final Map<Position, PowerUpType> powerUps;
    private Draco boss;
    private long nextId = 1;
    private long now;
    private int score;
    private String message = "";

    public World(MapDefinition map, RandomGenerator random) {
        this.map = Objects.requireNonNull(map);
        this.random = Objects.requireNonNull(random);
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            for (int x = 0; x < MapDefinition.WIDTH; x++) {
                Block block = Block.fromSymbol(map.rows().get(y).charAt(x));
                if (block != null) {
                    blocks.put(new Position(x, y), block);
                }
            }
        }
        powerUps = new LinkedHashMap<>(map.powerUps());
    }

    public MapDefinition map() { return map; }
    public RandomGenerator random() { return random; }
    public long newId() { return nextId++; }

    public long now() { return now; }
    public void advance(long millis) { now += millis; }
    public int secondsLeft() { return (int) Math.max(0, (TIME_LIMIT_MILLIS - now) / 1000); }
    public boolean timeUp() { return now >= TIME_LIMIT_MILLIS; }

    public int score() { return score; }
    public void addScore(int points) { score += points; }
    public String message() { return message; }
    public void announce(String text) { message = text; }

    public List<Player> players() { return Collections.unmodifiableList(players); }
    public Player primary() { return players.get(0); }
    public void addPlayer(Player player) { players.add(player); }
    public EntityStore<Enemy> enemies() { return enemies; }
    public EntityStore<Bomb> bombs() { return bombs; }
    public EntityStore<Explosion> explosions() { return explosions; }
    public Map<Position, Block> blocks() { return blocks; }
    public Map<Position, PowerUpType> powerUps() { return powerUps; }
    public Draco boss() { return boss; }

    public void setBoss(Draco draco) {
        boss = draco;
        enemies.add(draco);
    }

    public boolean walkable(Position p) { return MapDefinition.inside(p) && !blocks.containsKey(p); }
    public boolean anyPlayerAlive() { return players.stream().anyMatch(Player::alive); }
    public boolean enemiesCleared() { return enemies.all().stream().noneMatch(Enemy::alive); }

    /** Player hidup pada tile, atau null. */
    public Player playerAt(Position p) {
        return players.stream().filter(a -> a.alive() && a.position().equals(p)).findFirst().orElse(null);
    }

    public Player nearestPlayer(Position from) {
        return players.stream().filter(Player::alive)
                .min(Comparator.comparingInt(p -> p.position().distance(from)))
                .orElseGet(this::primary);
    }

    /** Bomb aktif pada tile, atau null. */
    public Bomb bombAt(Position p) {
        return bombs.first(b -> b.armed() && b.position().equals(p)).orElse(null);
    }

    /** Enemy hidup pada tile, atau null. */
    public Enemy enemyAt(Position p) {
        return enemies.first(e -> e.alive() && e.position().equals(p)).orElse(null);
    }

    public boolean inFlames(Position p) {
        return explosions.first(e -> e.active(now) && e.covers(p)).isPresent();
    }

    public int bombsOwned(Player owner) {
        return (int) bombs.all().stream().filter(b -> b.ownerId() == owner.id()).count();
    }

    /** Bomb milik pemain yang belum meledak; dipakai PvP agar slot kembali tepat saat meledak. */
    public int armedBombsOwned(Player owner) {
        return (int) bombs.all().stream().filter(b -> b.armed() && b.ownerId() == owner.id()).count();
    }

    public boolean bombCanEnter(Position p) {
        return walkable(p) && bombAt(p) == null && enemyAt(p) == null && playerAt(p) == null;
    }

    public boolean enemyCanEnter(Position p, Enemy self) {
        Enemy other = enemyAt(p);
        return walkable(p) && bombAt(p) == null && (other == null || other == self);
    }
}
