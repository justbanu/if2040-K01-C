package nangor.core;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import nangor.core.enemy.DracoState;

/**
 * Potret read-only keadaan game untuk renderer (terminal maupun Swing). Seluruh isinya immutable, jadi aman
 * dibaca dari thread lain tanpa lock. {@code terrain} berisi tanah saja (# D R . X); posisi entitas ada di
 * daftar view agar GUI dapat menganimasikannya. Terminal memakai {@link #composed()}.
 */
public record GameSnapshot(
        char[][] terrain,
        List<PlayerView> players, List<EnemyView> enemies, BossView boss,
        List<BombView> bombs, List<ExplosionView> explosions, List<PowerUpView> powerUps,
        List<Position> warningTiles, List<Position> attackTiles, List<Fx> effects,
        GameState state, String stationName,
        int score, int timeLeft, int enemiesLeft, boolean coop, String message,
        int killScore, int lifeBonus, int timeBonus, List<Integer> highScores, int highScoreRank) {

    public record PlayerView(int index, Position pos, Direction facing, int lives, int bombCapacity, int activeBombs,
                             int range, int speedPercent, BombType selected, boolean remoteUnlocked,
                             boolean invulnerable, boolean alive) { }

    public record EnemyView(int id, Position pos, boolean chaser, boolean chasing) { }

    public record BossView(String name, int id, Position pos, int health, int maxHealth, int phase, boolean vulnerable,
                           DracoState state, String attack) { }

    public record BombView(long id, Position pos, BombType type, double fuse, boolean sliding) { }

    public record ExplosionView(long id, Position center, List<Position> tiles, double progress) { }

    public record PowerUpView(long id, Position pos, PowerUpType type) { }

    public enum FxKind { EXPLOSION, HIT, PICKUP, ENEMY_DOWN, BLOCK_BREAK, BOSS_HIT, KICK, WIN, LOSE }

    public record Fx(FxKind kind, int x, int y) { }

    public GameSnapshot {
        Objects.requireNonNull(terrain, "terrain");
        Objects.requireNonNull(state, "state");
        terrain = deepCopy(terrain);
        players = List.copyOf(players);
        enemies = List.copyOf(enemies);
        bombs = List.copyOf(bombs);
        explosions = List.copyOf(explosions);
        powerUps = List.copyOf(powerUps);
        warningTiles = List.copyOf(warningTiles);
        attackTiles = List.copyOf(attackTiles);
        effects = List.copyOf(effects);
        highScores = List.copyOf(highScores);
        if (stationName == null) stationName = "";
    }

    @Override public char[][] terrain() { return deepCopy(terrain); }

    public int rows() { return terrain.length; }

    public int cols() { return terrain.length == 0 ? 0 : terrain[0].length; }

    /** Simbol tanah di kolom x, baris y; ' ' bila di luar grid. Tanpa menyalin array. */
    public char terrainAt(int x, int y) {
        if (y < 0 || y >= terrain.length || x < 0 || x >= terrain[y].length) return ' ';
        return terrain[y][x];
    }

    public PlayerView player(int index) {
        for (PlayerView p : players) if (p.index() == index) return p;
        return null;
    }

    public PlayerView player1() { return players.isEmpty() ? null : players.get(0); }

    public int totalLives() { return players.stream().mapToInt(PlayerView::lives).sum(); }

    /**
     * Gambar karakter lengkap untuk terminal. Legenda: # tembok, D blok, R blok baja, X pintu, + f s r h item,
     * o O @ bomb, ! peringatan, ^ serangan boss, * ledakan, E musuh, B boss, P pemain 1, 2 pemain 2.
     */
    public char[][] composed() {
        char[][] t = deepCopy(terrain);
        for (PowerUpView p : powerUps) put(t, p.pos(), p.type().symbol);
        for (BombView b : bombs) put(t, b.pos(), b.type().symbol);
        for (Position p : warningTiles) put(t, p, '!');
        for (Position p : attackTiles) put(t, p, '^');
        for (ExplosionView e : explosions) for (Position p : e.tiles()) put(t, p, '*');
        for (EnemyView e : enemies) put(t, e.pos(), 'E');
        if (boss != null && boss.health() > 0) put(t, boss.pos(), 'B');
        for (PlayerView p : players) if (p.alive()) put(t, p.pos(), p.index() == 0 ? 'P' : '2');
        return t;
    }

    private static void put(char[][] t, Position p, char c) {
        if (p.y() >= 0 && p.y() < t.length && p.x() >= 0 && p.x() < t[p.y()].length) t[p.y()][p.x()] = c;
    }

    private static char[][] deepCopy(char[][] src) {
        char[][] copy = new char[src.length][];
        for (int i = 0; i < src.length; i++) copy[i] = src[i].clone();
        return copy;
    }

    // record dengan array: equals/hashCode bawaan membandingkan referensi, jadi ditulis ulang
    @Override public boolean equals(Object o) {
        return o instanceof GameSnapshot g
                && score == g.score && timeLeft == g.timeLeft && enemiesLeft == g.enemiesLeft && coop == g.coop
                && state == g.state && stationName.equals(g.stationName) && Objects.equals(message, g.message)
                && Arrays.deepEquals(terrain, g.terrain) && players.equals(g.players) && enemies.equals(g.enemies)
                && Objects.equals(boss, g.boss) && bombs.equals(g.bombs) && explosions.equals(g.explosions)
                && powerUps.equals(g.powerUps) && warningTiles.equals(g.warningTiles) && attackTiles.equals(g.attackTiles);
    }

    @Override public int hashCode() {
        return Objects.hash(score, timeLeft, enemiesLeft, coop, state, stationName, message, players, enemies, boss,
                bombs, explosions, powerUps, warningTiles, attackTiles) * 31 + Arrays.deepHashCode(terrain);
    }

    @Override public String toString() {
        return "GameSnapshot[" + state + ", " + stationName + ", score=" + score + ", timeLeft=" + timeLeft + "s, "
                + players.size() + " player(s), " + enemiesLeft + " enemies]";
    }
}
