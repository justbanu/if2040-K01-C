package nangor.core;

import java.util.List;
import java.util.Set;
import nangor.core.bomb.BombType;
import nangor.core.enemy.AttackPattern;
import nangor.core.map.Position;

/** Salinan immutable untuk renderer; tidak ada referensi ke state yang masih berubah. */
public record GameSnapshot(GameState state, List<String> board, PlayerView player,
                           List<EnemyView> enemies, List<BombView> bombs,
                           Set<Position> explosions, Set<Position> warning, Set<Position> attack,
                           int score, long elapsedMillis, int secondsLeft, String message,
                           String bossStage, AttackPattern bossAttack, int bossPhase, boolean vulnerable,
                           List<PlayerView> players, List<String> terrain) {
    /** Penanda tahap boss pada arena PvP (tidak ada Draco). */
    public static final String PVP_STAGE = "PVP";

    public GameSnapshot {
        board = List.copyOf(board);
        enemies = List.copyOf(enemies);
        bombs = List.copyOf(bombs);
        explosions = Set.copyOf(explosions);
        warning = Set.copyOf(warning);
        attack = Set.copyOf(attack);
        players = List.copyOf(players);
        terrain = List.copyOf(terrain);
    }

    /** Snapshot dari mode PvP: renderer menyembunyikan Draco dan skor. */
    public boolean pvp() { return PVP_STAGE.equals(bossStage); }

    public record PlayerView(Position position, int lives, int capacity, int occupiedSlots,
                             int range, double speed, BombType selected, boolean remote, boolean invulnerable,
                             long shieldCooldownMillis) { }

    public record EnemyView(long id, Position position, int health, String kind, String behavior) { }

    public record BombView(Position position, BombType type, int range, boolean armed, long id, boolean sliding) { }
}
