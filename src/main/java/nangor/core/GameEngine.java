package nangor.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import nangor.core.GameSnapshot.Fx;
import nangor.core.GameSnapshot.FxKind;
import nangor.core.enemy.ChaseEnemy;
import nangor.core.enemy.Draco;
import nangor.core.enemy.DracoState;
import nangor.core.enemy.Enemy;
import nangor.core.enemy.EnemyManager;
import nangor.core.map.DestructibleBlock;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.core.map.MapValidationException;
import nangor.core.map.ReinforcedBlock;
import nangor.core.map.Tile;
import nangor.core.map.WallTile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Inti permainan. Seluruh state hanya boleh disentuh oleh thread game loop (input datang lewat antrean), jadi
 * tidak butuh lock. Waktu bomb/pemain memakai milidetik ({@code nowMs}, berhenti saat pause); musuh memakai
 * detik ({@code dt}), sesuai kelas masing-masing.
 */
public final class GameEngine {
    private static final Logger log = LoggerFactory.getLogger(GameEngine.class);

    public static final int PAUSE_ITEMS = 3; // resume, restart, menu
    public static final long EXPLOSION_MS = 500;
    public static final long MESSAGE_MS = 2500;
    private static final double SLIDE_STEP = 0.08; // detik per tile saat bomb ditendang
    private static final long ENEMY_ID_BASE = 1000; // id target pada Explosion.damaged

    private final GameConfig config;
    private final EventBus<GameEvent> bus;

    private GameState state = GameState.MENU;
    private MapDefinition map;
    private Path mapPath;
    private boolean coop;
    private final List<Player> players = new ArrayList<>();
    private final List<Position> spawns = new ArrayList<>();
    private int[] knownLives = new int[0];
    private EnemyManager enemies;
    private final Set<Enemy> deadSeen = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<Bomb> bombs = new ArrayList<>();
    private final Set<Bomb> solid = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Bomb, Direction> sliding = new IdentityHashMap<>();
    private final Map<Bomb, Double> slideTimers = new IdentityHashMap<>();
    private final List<Explosion> explosions = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();
    private final List<Fx> fx = new ArrayList<>();

    private double clockSeconds;
    private long nowMs;
    private double timerMs;
    private long nextId = 1;
    private Random rng = new Random();
    private Position guaranteedRemote;

    private int killPoints, lifeBonus, timeBonus;
    private int menuIndex, pauseIndex;
    private String errorMessage;
    private String infoMessage;
    private long infoUntil;
    private List<Integer> highScores = List.of();
    private int highScoreRank;

    public GameEngine(GameConfig config) { this(config, new EventBus<>()); }

    public GameEngine(GameConfig config, EventBus<GameEvent> bus) {
        this.config = config;
        this.bus = bus;
    }

    // ================================================================== inisialisasi (F00)

    /** Memuat map dari file lalu memulai permainan. false bila map tidak valid (pesan ada di {@link #getError()}). */
    public boolean startGame(boolean coopMode, Path path) {
        try {
            MapDefinition m = MapLoader.load(path);
            this.mapPath = path;
            init(m, coopMode);
            return true;
        } catch (IOException e) {
            errorMessage = "Map tidak bisa dibaca: " + path + " (" + e.getMessage() + ")";
        } catch (MapValidationException e) {
            errorMessage = "Map tidak valid: " + e.getMessage();
        }
        log.warn("Gagal memulai permainan dari {}: {}", path, errorMessage);
        return false;
    }

    /** F00.2 - menyiapkan semua entitas lalu masuk ke PLAYING. */
    public void init(MapDefinition m, boolean coopMode) {
        this.map = m;
        this.coop = coopMode;
        players.clear();
        spawns.clear();
        bombs.clear();
        solid.clear();
        sliding.clear();
        slideTimers.clear();
        explosions.clear();
        powerUps.clear();
        fx.clear();
        deadSeen.clear();
        nextId = 1;
        clockSeconds = 0;
        nowMs = 0;
        timerMs = config.timerSeconds() * 1000;
        killPoints = lifeBonus = timeBonus = 0;
        rng = config.seed() == 0 ? new Random() : new Random(config.seed());

        Position first = m.getPlayerSpawn();
        addPlayer(first);
        if (coopMode) addPlayer(nearestFree(first, null, true));
        enemies = new EnemyManager(m);
        guaranteedRemote = nearestDestructible(first);
        infoMessage = null;
        errorMessage = null;
        highScoreRank = 0;
        pauseIndex = 0;
        state = GameState.PLAYING;
        log.info("Permainan dimulai: map={} coop={} remoteBlock={}", mapPath, coopMode, guaranteedRemote);
    }

    private void addPlayer(Position spawn) {
        Player p = new Player(players.size(), spawn);
        players.add(p);
        spawns.add(spawn);
        knownLives = players.stream().mapToInt(x -> x.lives).toArray();
    }

    /** F00.4 - kembali ke kondisi awal (map dimuat ulang agar block pulih). */
    public void restart() {
        if (map == null) return;
        log.info("Restart");
        if (mapPath != null && startGame(coop, mapPath)) return;
        init(map, coop);
    }

    /** Destructible Block (bukan Reinforced) terdekat dari spawn: selalu menjatuhkan Remote Detonator (F06.3.9). */
    private Position nearestDestructible(Position from) {
        Position best = null;
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            for (int x = 0; x < MapDefinition.WIDTH; x++) {
                Position p = new Position(x, y);
                Tile t = map.getTile(p);
                if (t instanceof DestructibleBlock && !(t instanceof ReinforcedBlock) && !t.isWalkable()) {
                    if (best == null || p.manhattan(from) < best.manhattan(from)) best = p;
                }
            }
        }
        return best;
    }

    // ================================================================== perintah dari tombol

    /** Menjalankan satu command; kesalahan aturan tidak boleh menjatuhkan game loop. */
    public void handle(GameCommand c) {
        try {
            c.execute(this);
        } catch (RuntimeException e) {
            log.error("Command gagal: {}", c, e);
            setMessage("Terjadi kesalahan: " + e.getMessage());
        }
    }

    /** Dipakai {@code GameCommand.Action} bawaan KeyBindings. */
    public void action(GameCommand.Action a) {
        switch (a) {
            case PLACE -> { place(0); return; }
            case DETONATE -> { detonate(0); return; }
            case INVALID -> {
                if (state == GameState.MENU) errorMessage = "Pilihan tidak valid. Tekan 1-" + MenuOption.values().length + " atau W/S lalu Enter.";
                return;
            }
            default -> { }
        }
        GameState next = state.after(a);
        if (next == null) return; // aksi tidak berlaku pada state ini
        switch (a) {
            case START -> menuSelect(MenuOption.START);
            case HELP -> { errorMessage = null; state = GameState.HELP; }
            case BACK -> { errorMessage = null; state = GameState.MENU; }
            case EXIT -> { state = GameState.EXIT; bus.publish(new GameEvent.ExitRequested()); }
            case PAUSE -> { pauseIndex = 0; state = next; }
            case RESTART -> restart();
            default -> { }
        }
    }

    public void menuSelect(MenuOption option) {
        if (state != GameState.MENU) return;
        errorMessage = null;
        menuIndex = option.ordinal();
        switch (option) {
            case START -> startGame(false, config.mapPath());
            case COOP -> startGame(true, config.mapPath());
            case CUSTOM -> {
                if (Files.isRegularFile(config.customMapPath())) startGame(false, config.customMapPath());
                else errorMessage = "Belum ada custom map. Buat dulu lewat Map Maker.";
            }
            case MAP_MAKER -> bus.publish(new GameEvent.MapMakerRequested());
            case HELP -> state = GameState.HELP;
            case EXIT -> action(GameCommand.Action.EXIT);
        }
    }

    public void navigate(int delta) {
        if (state == GameState.MENU) {
            errorMessage = null;
            menuIndex = Math.floorMod(menuIndex + delta, MenuOption.values().length);
        } else if (state == GameState.PAUSED) {
            pauseIndex = Math.floorMod(pauseIndex + delta, PAUSE_ITEMS);
        }
    }

    public void confirm() {
        switch (state) {
            case MENU -> menuSelect(MenuOption.values()[menuIndex]);
            case PAUSED -> {
                switch (pauseIndex) {
                    case 0 -> action(GameCommand.Action.PAUSE);
                    case 1 -> action(GameCommand.Action.RESTART);
                    default -> action(GameCommand.Action.BACK);
                }
            }
            case WIN, LOSE -> action(GameCommand.Action.BACK);
            default -> { }
        }
    }

    public void setError(String message) { this.errorMessage = message; }

    // ================================================================== aksi pemain (F01, F02)

    public void move(Direction d) { move(0, d); }

    public void move(int index, Direction d) {
        Player p = player(index);
        if (state != GameState.PLAYING || p == null || !p.alive()) return;
        p.face(d);
        if (!p.canMove(nowMs)) return;
        Position target = p.position.translate(d);
        if (!map.isWalkable(target) || enemyAt(target) != null) return;
        Bomb b = bombAt(target);
        if (b != null && solid.contains(b)) { // bomb solid: tendang (B02) atau berhenti
            if (config.bombKick() && canSlideTo(target.translate(d))) {
                sliding.put(b, d);
                slideTimers.put(b, 0.0);
                p.nextMove = nowMs + p.moveInterval();
                fx.add(new Fx(FxKind.KICK, target.x(), target.y()));
            }
            return;
        }
        p.moveTo(target, nowMs);
        releaseBombs();
        pickUp(p);
    }

    public void place() { place(0); }

    public void place(int index) {
        Player p = player(index);
        if (state != GameState.PLAYING || p == null || !p.alive()) return;
        if (activeBombsOf(p) >= p.bombCapacity) { setMessage("Kapasitas bomb penuh"); return; }
        if (bombAt(p.position) != null) { setMessage("Sudah ada bomb di tile ini"); return; }
        bombs.add(p.selected.create(nextId++, p, nowMs));
    }

    public void select(BombType type) { select(0, type); }

    public void select(int index, BombType type) {
        Player p = player(index);
        if (state != GameState.PLAYING || p == null) return;
        if (!p.select(type)) { setMessage("Remote Bomb butuh Remote Detonator dulu!"); return; }
        setMessage((coop ? "P" + (index + 1) + ": " : "") + "Bomb dipilih: " + type.name().charAt(0) + type.name().substring(1).toLowerCase());
    }

    public void detonate() { detonate(0); }

    public void detonate(int index) {
        Player p = player(index);
        if (state != GameState.PLAYING || p == null) return;
        List<Bomb> mine = new ArrayList<>();
        for (Bomb b : bombs) if (b.armed && b.type == BombType.REMOTE && b.owner == p.id) mine.add(b);
        if (mine.isEmpty()) { setMessage("Tidak ada Remote Bomb aktif"); return; }
        for (Bomb b : mine) detonateChain(b);
    }

    /** Memindahkan pemain tanpa aturan gerak. Untuk tes dan debugging, bukan untuk gameplay. */
    public void teleport(int index, Position to) {
        Player p = player(index);
        if (p != null && map != null && map.inBounds(to)) p.position = to;
    }

    public void togglePause() { action(GameCommand.Action.PAUSE); }

    // ================================================================== loop update

    public void update(double dt) {
        if (state != GameState.PLAYING) return;
        clockSeconds += dt;
        nowMs = (long) (clockSeconds * 1000);
        timerMs = Math.max(0, timerMs - dt * 1000);
        for (Player p : players) p.tick(nowMs);

        releaseBombs();
        slideBombs(dt);
        for (Bomb b : new ArrayList<>(bombs)) if (b.due(nowMs)) detonateChain(b);

        updateEnemies(dt);
        syncDamage();
        updateExplosions();
        bombs.removeIf(b -> {
            boolean gone = !b.armed && nowMs >= b.releaseAt; // slot bomb kembali setelah efek ledakan selesai
            if (gone) solid.remove(b);
            return gone;
        });
        collectKills();
        for (Player p : players) if (p.alive()) pickUp(p);
        checkGameOver();
    }

    private void updateEnemies(double dt) {
        Player target = nearestAlivePlayer();
        if (target == null) return;
        enemies.update(dt, map, target);
        // pemain lain (co-op) juga harus terkena kontak dan serangan Draco
        for (Player p : players) {
            if (p == target || !p.alive()) continue;
            for (Enemy e : enemies.getEnemies()) e.checkContact(p);
        }
        Draco boss = enemies.getBoss();
        if (boss != null && boss.isAlive() && boss.getState() == DracoState.ATTACKING) {
            for (Player p : players) {
                if (p.alive() && boss.getAttackTiles().contains(p.position)) p.takeDamage(); // kebal 1,5 dtk mencegah dobel
            }
        }
    }

    private Player nearestAlivePlayer() {
        Player best = null;
        Position ref = enemies.getBoss() != null ? enemies.getBoss().getPosition() : null;
        for (Player p : players) {
            if (!p.alive()) continue;
            if (best == null || (ref != null && p.position.manhattan(ref) < best.position.manhattan(ref))) best = p;
        }
        return best;
    }

    // ================================================================== bomb

    private void releaseBombs() {
        for (Bomb b : bombs) {
            if (!b.armed || solid.contains(b)) continue;
            Player owner = playerById(b.owner);
            if (owner == null || !owner.alive() || !owner.position.equals(b.position)) solid.add(b);
        }
    }

    private void slideBombs(double dt) {
        for (Bomb b : new ArrayList<>(sliding.keySet())) {
            if (!b.armed) { sliding.remove(b); slideTimers.remove(b); continue; }
            double t = slideTimers.get(b) + dt;
            while (t >= SLIDE_STEP) {
                t -= SLIDE_STEP;
                Position next = b.position.translate(sliding.get(b));
                if (canSlideTo(next)) b.position = next;
                else { sliding.remove(b); slideTimers.remove(b); t = 0; break; }
            }
            if (sliding.containsKey(b)) slideTimers.put(b, t);
        }
    }

    private boolean canSlideTo(Position p) {
        if (!map.inBounds(p) || !map.isWalkable(p) || bombAt(p) != null || enemyAt(p) != null) return false;
        for (Player pl : players) if (pl.alive() && pl.position.equals(p)) return false;
        return true;
    }

    private Bomb bombAt(Position p) {
        for (Bomb b : bombs) if (b.armed && b.position.equals(p)) return b;
        return null;
    }

    private int activeBombsOf(Player p) {
        int n = 0;
        for (Bomb b : bombs) if (b.owner == p.id) n++;
        return n;
    }

    // ================================================================== ledakan (F03)

    private void detonateChain(Bomb first) {
        Deque<Bomb> queue = new ArrayDeque<>();
        queue.add(first);
        while (!queue.isEmpty()) {
            Bomb b = queue.poll();
            if (!b.armed) continue; // rantai ledakan dibatasi: setiap bomb hanya meledak sekali
            b.armed = false;
            b.releaseAt = nowMs + EXPLOSION_MS;
            sliding.remove(b);
            slideTimers.remove(b);
            Explosion.Spread spread = Explosion.calculateSpread(b, blockView(), map::inBounds);
            for (Position p : spread.destroyedBlocks()) breakBlock(p, b.type);
            Explosion ex = new Explosion(nextId++, b, spread.tiles(), nowMs);
            explosions.add(ex);
            fx.add(new Fx(FxKind.EXPLOSION, b.position.x(), b.position.y()));
            bus.publish(new GameEvent.BombExploded(b.type, b.position));
            applyEffects(ex, queue);
        }
    }

    /** Tampilan block untuk perhitungan sebaran ledakan (Block hanya mencakup block yang masih berdiri). */
    private Map<Position, Block> blockView() {
        Map<Position, Block> view = new HashMap<>();
        for (int y = 0; y < MapDefinition.HEIGHT; y++) {
            for (int x = 0; x < MapDefinition.WIDTH; x++) {
                Position p = new Position(x, y);
                Tile t = map.getTile(p);
                if (t instanceof WallTile) view.put(p, Block.INDESTRUCTIBLE);
                else if (t instanceof ReinforcedBlock && !t.isWalkable()) view.put(p, Block.REINFORCED);
                else if (t instanceof DestructibleBlock && !t.isWalkable()) view.put(p, Block.DESTRUCTIBLE);
            }
        }
        return view;
    }

    private void breakBlock(Position p, BombType type) {
        Tile t = map.getTile(p);
        boolean plain = t instanceof DestructibleBlock && !(t instanceof ReinforcedBlock);
        map.hitTile(p, type);
        if (!map.isWalkable(p)) return;
        fx.add(new Fx(FxKind.BLOCK_BREAK, p.x(), p.y()));
        if (!plain) return;
        PowerUpType drop = p.equals(guaranteedRemote) ? PowerUpType.REMOTE : Block.DESTRUCTIBLE.rollPowerUp(rng).orElse(null);
        if (drop != null) powerUps.add(new PowerUp(nextId++, p, drop));
    }

    private void updateExplosions() {
        for (Explosion ex : new ArrayList<>(explosions)) {
            Deque<Bomb> chain = new ArrayDeque<>();
            applyEffects(ex, chain);
            for (Bomb b : chain) detonateChain(b);
        }
        explosions.removeIf(ex -> nowMs >= ex.endAt);
    }

    /** Damage ke pemain/musuh pada tile ledakan (sekali per target) dan pemicu bomb lain. */
    private void applyEffects(Explosion ex, Deque<Bomb> chain) {
        List<Enemy> all = enemies.getEnemies();
        for (Position tile : ex.tiles) {
            for (Player p : players) {
                if (p.alive() && p.position.equals(tile) && !ex.damaged.contains(p.id) && p.takeDamage()) ex.damaged.add(p.id);
            }
            for (int i = 0; i < all.size(); i++) {
                Enemy e = all.get(i);
                if (!e.isAlive() || !e.getPosition().equals(tile) || ex.damaged.contains(ENEMY_ID_BASE + i)) continue;
                if (e == enemies.getBoss()) {
                    if (!enemies.getBoss().isVulnerable()) continue; // boss hanya kena saat rentan
                    enemies.getBoss().takeBombDamage(ex.type);
                    fx.add(new Fx(FxKind.BOSS_HIT, tile.x(), tile.y()));
                } else {
                    e.takeDamage(1);
                }
                ex.damaged.add(ENEMY_ID_BASE + i);
            }
            Bomb other = bombAt(tile);
            if (other != null) chain.add(other);
        }
        syncDamage();
    }

    // ================================================================== damage, respawn, item

    /** Mendeteksi pengurangan nyawa (dari ledakan, kontak, atau serangan boss) lalu memproses respawn. */
    private void syncDamage() {
        for (int i = 0; i < players.size(); i++) {
            Player p = players.get(i);
            if (p.lives >= knownLives[i]) { knownLives[i] = Math.max(knownLives[i], p.lives); continue; }
            knownLives[i] = p.lives;
            log.info("P{} terkena damage, nyawa tersisa {}", i + 1, p.lives);
            fx.add(new Fx(FxKind.HIT, p.position.x(), p.position.y()));
            bus.publish(new GameEvent.PlayerDamaged(i, p.lives));
            if (p.alive()) p.respawn(nearestFree(spawns.get(i), p, false), nowMs);
        }
    }

    /** F01.2.4 - spawn bila kosong; bila tidak, tile kosong terdekat yang dapat dilalui. */
    private Position nearestFree(Position origin, Player ignore, boolean excludeOrigin) {
        Deque<Position> q = new ArrayDeque<>();
        Set<Position> seen = new HashSet<>();
        q.add(origin);
        seen.add(origin);
        while (!q.isEmpty()) {
            Position p = q.poll();
            if (!(excludeOrigin && p.equals(origin)) && isFree(p, ignore)) return p;
            for (Direction d : Direction.values()) {
                Position n = p.translate(d);
                if (map.inBounds(n) && !(map.getTile(n) instanceof WallTile) && seen.add(n)) q.add(n);
            }
        }
        return origin;
    }

    private boolean isFree(Position p, Player ignore) {
        if (!map.isWalkable(p) || bombAt(p) != null) return false;
        if (enemies != null && enemyAt(p) != null) return false;
        for (Player o : players) if (o != ignore && o.alive() && o.position.equals(p)) return false;
        return true;
    }

    private Enemy enemyAt(Position p) {
        for (Enemy e : enemies.getEnemies()) if (e.isAlive() && e.getPosition().equals(p)) return e;
        return null;
    }

    private void pickUp(Player p) {
        for (PowerUp pu : new ArrayList<>(powerUps)) {
            if (!pu.position.equals(p.position)) continue;
            p.apply(pu.type);
            powerUps.remove(pu);
            setMessage((coop ? "P" + (p.id + 1) + " " : "") + "ambil " + label(pu.type));
            fx.add(new Fx(FxKind.PICKUP, p.position.x(), p.position.y()));
            bus.publish(new GameEvent.PowerUpCollected((int) p.id, pu.type));
        }
    }

    private static String label(PowerUpType t) {
        return switch (t) {
            case BOMB_UP -> "Bomb Up";
            case FIRE_UP -> "Fire Up";
            case SPEED_UP -> "Speed Up";
            case REMOTE -> "Remote Detonator";
            case HEART -> "Heart";
        };
    }

    private void collectKills() {
        enemies.collectNewScore(); // menandai musuh yang sudah dihitung
        List<Enemy> all = enemies.getEnemies();
        for (Enemy e : all) {
            if (e.isAlive() || !deadSeen.add(e)) continue;
            int pts = e.getScoreValue();
            killPoints += pts;
            fx.add(new Fx(FxKind.ENEMY_DOWN, e.getPosition().x(), e.getPosition().y()));
            bus.publish(new GameEvent.EnemyDefeated(e == enemies.getBoss() ? "Draco" : "Enemy", pts));
        }
    }

    // ================================================================== akhir permainan (F09.4)

    private void checkGameOver() {
        if (state != GameState.PLAYING) return;
        boolean anyAlive = players.stream().anyMatch(Player::alive);
        boolean atExit = players.stream().anyMatch(p -> p.alive() && p.position.equals(map.getExit()));
        if (anyAlive && enemies.allDefeated() && atExit) {
            int lives = players.stream().mapToInt(p -> p.lives).sum();
            lifeBonus = ScoreCalculator.lifeBonus(lives);
            timeBonus = ScoreCalculator.timeBonus((int) Math.floor(timerMs / 1000));
            finish(GameState.WIN);
        } else if (!anyAlive || timerMs <= 0) {
            finish(GameState.LOSE);
        }
    }

    private void finish(GameState result) {
        state = result;
        fx.add(new Fx(result == GameState.WIN ? FxKind.WIN : FxKind.LOSE, 0, 0));
        log.info("Permainan selesai: {} skor={}", result, score());
        bus.publish(new GameEvent.GameEnded(result, score(), coop));
    }

    // ================================================================== getter & snapshot

    public int score() { return killPoints + lifeBonus + timeBonus; }

    public GameState getState() { return state; }
    public boolean isCoop() { return coop; }
    public int getMenuIndex() { return menuIndex; }
    public int getPauseIndex() { return pauseIndex; }
    public String getError() { return errorMessage; }
    public MapDefinition getMap() { return map; }
    public EnemyManager getEnemyManager() { return enemies; }
    public int getKillPoints() { return killPoints; }
    public int getTimeLeftSeconds() { return (int) Math.ceil(timerMs / 1000.0); }
    public GameConfig getConfig() { return config; }

    public Optional<String> getMessage() { return nowMs < infoUntil && infoMessage != null ? Optional.of(infoMessage) : Optional.empty(); }

    public void setHighScores(List<Integer> top, int rank) {
        this.highScores = List.copyOf(top);
        this.highScoreRank = rank;
    }

    private void setMessage(String m) { infoMessage = m; infoUntil = nowMs + MESSAGE_MS; }

    Player player(int i) { return i >= 0 && i < players.size() ? players.get(i) : null; }

    private Player playerById(long id) {
        for (Player p : players) if (p.id == id) return p;
        return null;
    }

    /** Potret keadaan sekarang. Efek sesaat (ledakan, hit, dst.) ikut terbawa lalu dikosongkan. */
    public GameSnapshot snapshot() {
        char[][] terrain = new char[MapDefinition.HEIGHT][MapDefinition.WIDTH];
        List<GameSnapshot.PlayerView> pv = new ArrayList<>();
        List<GameSnapshot.EnemyView> ev = new ArrayList<>();
        List<GameSnapshot.BombView> bv = new ArrayList<>();
        List<GameSnapshot.ExplosionView> xv = new ArrayList<>();
        List<GameSnapshot.PowerUpView> uv = new ArrayList<>();
        List<Position> warn = new ArrayList<>(), attack = new ArrayList<>();
        GameSnapshot.BossView boss = null;
        int left = 0;
        String station = "";
        if (map != null) {
            station = prettyName();
            for (int y = 0; y < MapDefinition.HEIGHT; y++)
                for (int x = 0; x < MapDefinition.WIDTH; x++) terrain[y][x] = map.getTile(new Position(x, y)).getSymbol();
            terrain[map.getExit().y()][map.getExit().x()] = 'X';
            for (Player p : players) {
                pv.add(new GameSnapshot.PlayerView((int) p.id, p.position, p.direction, p.lives, p.bombCapacity, activeBombsOf(p),
                        p.blastRange, p.getSpeedPercent(), p.selected, p.remoteUnlocked, p.invulnerable(nowMs), p.alive()));
            }
            List<Enemy> all = enemies.getEnemies();
            for (int i = 0; i < all.size(); i++) {
                Enemy e = all.get(i);
                if (e == enemies.getBoss()) continue;
                if (e.isAlive()) {
                    ev.add(new GameSnapshot.EnemyView(i, e.getPosition(), e instanceof ChaseEnemy, e instanceof ChaseEnemy c && c.isChasing()));
                }
            }
            for (Enemy e : all) if (e.isAlive()) left++;
            Draco d = enemies.getBoss();
            if (d != null) {
                boolean attacking = d.getState() == DracoState.WARNING || d.getState() == DracoState.ATTACKING;
                boss = new GameSnapshot.BossView("Draco", all.indexOf(d), d.getPosition(), d.getHealth(), Draco.MAX_HEALTH, d.getPhase(),
                        d.isVulnerable(), d.getState(), attacking && d.getCurrentAttack() != null ? pretty(d.getCurrentAttack().name()) : "");
                if (d.isAlive()) {
                    if (d.getState() == DracoState.WARNING) warn.addAll(d.getAttackTiles());
                    if (d.getState() == DracoState.ATTACKING) attack.addAll(d.getAttackTiles());
                }
            }
            for (Bomb b : bombs) {
                if (!b.armed) continue;
                double fuse = b.type == BombType.REMOTE ? 0 : Math.min(1.0, (nowMs - b.placedAtMs()) / (double) b.type.fuseMs());
                bv.add(new GameSnapshot.BombView(b.id, b.position, b.type, fuse, sliding.containsKey(b)));
            }
            for (Explosion ex : explosions) {
                double progress = 1.0 - Math.max(0, ex.endAt - nowMs) / (double) EXPLOSION_MS;
                xv.add(new GameSnapshot.ExplosionView(ex.id, ex.position, new ArrayList<>(ex.tiles), progress));
            }
            for (PowerUp pu : powerUps) uv.add(new GameSnapshot.PowerUpView(pu.id, pu.position, pu.type));
        }
        List<Fx> effects = new ArrayList<>(fx);
        fx.clear();
        return new GameSnapshot(terrain, pv, ev, boss, bv, xv, uv, warn, attack, effects, state, station,
                score(), getTimeLeftSeconds(), left, coop, getMessage().orElse(null),
                killPoints, lifeBonus, timeBonus, highScores, highScoreRank);
    }

    private String prettyName() {
        String n = mapPath == null ? "Map" : mapPath.getFileName().toString().replaceFirst("\\.[^.]*$", "").replace('_', ' ').replace('-', ' ');
        StringBuilder sb = new StringBuilder();
        for (String w : n.split(" ")) if (!w.isEmpty()) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
        return sb.toString().trim();
    }

    private static String pretty(String enumName) {
        StringBuilder sb = new StringBuilder();
        for (String w : enumName.split("_")) sb.append(w.charAt(0)).append(w.substring(1).toLowerCase()).append(' ');
        return sb.toString().trim();
    }
}
