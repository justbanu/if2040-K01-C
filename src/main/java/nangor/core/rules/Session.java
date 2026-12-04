package nangor.core.rules;

import java.util.Optional;
import java.util.random.RandomGenerator;
import nangor.core.GameState;
import nangor.core.enemy.Draco;
import nangor.core.enemy.Enemy;
import nangor.core.enemy.NormalEnemy;
import nangor.core.entity.Player;
import nangor.core.event.EventBus;
import nangor.core.event.GameEvent;
import nangor.core.map.EnemySpec;
import nangor.core.map.MapDefinition;
import nangor.core.map.Position;
import nangor.core.world.World;

/** Satu permainan dari inisialisasi (F00.2) sampai selesai. Restart berarti membuat Session baru. */
public final class Session {
    private final World world;
    private final DamageSystem damage;
    private final ExplosionSystem explosions;
    private final BombSystem bombs;
    private final PlayerActions actions;
    private final GameRules rules;
    /** Hanya ada pada mode PvP (map dengan dua spawn). */
    private final PowerUpSpawner spawner;

    public Session(MapDefinition map, RandomGenerator random, EventBus<GameEvent> events,
                   boolean cooperative) {
        boolean pvp = map.pvp();
        world = new World(map, random);
        RespawnService respawn = new RespawnService(world);
        PickupService pickups = new PickupService(world, events, cooperative && !pvp);
        damage = new DamageSystem(world, respawn, pickups, events, pvp);
        PowerUpPool pool = new PowerUpPool(world);
        explosions = new ExplosionSystem(world, events, pool);
        bombs = new BombSystem(world, explosions, events, pvp);
        actions = new PlayerActions(world, bombs, damage, pickups, pvp);
        rules = new GameRules(world);
        spawner = pvp ? new PowerUpSpawner(world, pool) : null;

        if (pvp) {
            addPvpPlayer(map.playerSpawn());
            addPvpPlayer(map.secondSpawn());
            world.announce("PvP: kalahkan lawanmu!");
            return;
        }
        world.addPlayer(new Player(world.newId(), map.playerSpawn()));
        EnemyEnvironment environment = new EnemyEnvironment(world, damage, events);
        for (EnemySpec spec : map.enemies()) {
            world.enemies().add(new NormalEnemy(world.newId(), spec, environment));
        }
        world.setBoss(new Draco(world.newId(), map.bossSpawn(), environment));
        if (cooperative) {
            world.addPlayer(new Player(world.newId(), respawn.joiningTile().orElseThrow(
                    () -> new IllegalStateException("Map tidak memiliki tile untuk pemain kedua"))));
        }
        world.announce("Kalahkan 5 enemy dan Draco, lalu masuk X.");
    }

    private void addPvpPlayer(Position spawn) {
        Player player = new Player(world.newId(), spawn);
        player.setBombCapacity(PvpRules.BOMB_CAPACITY);
        player.setShieldCooldownMillis(PvpRules.SHIELD_COOLDOWN_MILLIS);
        world.addPlayer(player);
    }

    public World world() { return world; }
    public PlayerActions actions() { return actions; }
    public DamageSystem damage() { return damage; }
    public ExplosionSystem explosions() { return explosions; }

    /** Satu langkah simulasi lengkap, deterministik (dipakai tes). */
    public Optional<GameState> tick(long millis) {
        advanceWorld(millis);
        updateEnemies();
        return settle();
    }

    /** Langkah bomb dan map: waktu, fuse, ledakan, damage. */
    public Optional<GameState> tickWorld(long millis) {
        advanceWorld(millis);
        return settle();
    }

    /** Langkah enemy dan boss pada waktu dunia saat ini. */
    public Optional<GameState> tickEnemies() {
        updateEnemies();
        return settle();
    }

    private void advanceWorld(long millis) {
        world.advance(millis);
        bombs.update();
        if (spawner != null) {
            spawner.update();
        }
        damage.apply();
    }

    private void updateEnemies() {
        for (Enemy enemy : world.enemies().all()) {
            if (!world.anyPlayerAlive()) {
                return;
            }
            enemy.update(world.now());
        }
    }

    /** Terapkan damage yang tertunda lalu periksa kondisi akhir. */
    public Optional<GameState> settle() {
        damage.apply();
        return spawner != null ? PvpRules.evaluate(world) : rules.evaluate();
    }
}
