package nangor.core.rules;

import java.util.List;
import java.util.Optional;
import nangor.core.GameState;
import nangor.core.bomb.BombType;
import nangor.core.entity.Player;
import nangor.core.world.World;

/** Semua angka dan kondisi akhir khusus mode PvP. Mode single-player dan co-op tidak memakai class ini. */
public final class PvpRules {
    /** Lebih lama dari {@link Player#SHIELD_COOLDOWN_MILLIS} (12 dtk) agar perisai tidak bisa di-spam. */
    public static final long SHIELD_COOLDOWN_MILLIS = 18_000;
    /** Batas atas cooldown setelah perisai berhasil memblokir ledakan, per jenis bomb. */
    public static final long SHIELD_RESET_NORMAL_MILLIS = 3_000;
    public static final long SHIELD_RESET_PUMPED_MILLIS = 1_000;
    public static final long SHIELD_RESET_REMOTE_MILLIS = 0;
    /** Kapasitas bomb awal sekaligus maksimum tiap pemain. */
    public static final int BOMB_CAPACITY = 3;
    /** Jeda kemunculan power-up: MIN + random * EXTRA, yaitu 5–8 detik. */
    public static final long POWER_UP_MIN_DELAY_MILLIS = 5_000;
    public static final long POWER_UP_EXTRA_DELAY_MILLIS = 3_000;
    public static final int MAX_POWER_UPS = 3;

    private PvpRules() { }

    static long shieldReset(BombType type) {
        return switch (type) {
            case NORMAL -> SHIELD_RESET_NORMAL_MILLIS;
            case PUMPED -> SHIELD_RESET_PUMPED_MILLIS;
            case REMOTE -> SHIELD_RESET_REMOTE_MILLIS;
        };
    }

    /** Pemain terakhir yang hidup menang; keduanya mati bersamaan atau waktu habis berarti seri. */
    static Optional<GameState> evaluate(World world) {
        List<Player> players = world.players();
        List<Player> alive = players.stream().filter(Player::alive).toList();
        if (alive.size() == 1) {
            world.announce("P" + (players.indexOf(alive.get(0)) + 1) + " menang!");
            return Optional.of(GameState.WIN);
        }
        if (alive.isEmpty() || world.timeUp()) {
            world.announce("Seri.");
            return Optional.of(GameState.LOSE);
        }
        return Optional.empty();
    }
}
