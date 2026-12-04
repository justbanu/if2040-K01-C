package nangor.core.rules;

import java.util.Optional;
import nangor.core.GameState;
import nangor.core.entity.Player;
import nangor.core.score.ScoreCalculator;
import nangor.core.world.World;

/** F09.4. Waktu habis atau nyawa habis diperiksa lebih dulu daripada kemenangan. */
final class GameRules {
    private final World world;

    GameRules(World world) {
        this.world = world;
    }

    /** Hasil akhir bila permainan selesai; bonus skor diberikan pada saat WIN diputuskan. */
    Optional<GameState> evaluate() {
        if (!world.anyPlayerAlive() || world.timeUp()) {
            world.announce(world.timeUp() ? "Waktu habis." : "Nyawa habis.");
            return Optional.of(GameState.LOSE);
        }
        boolean atExit = world.players().stream()
                .anyMatch(p -> p.alive() && p.position().equals(world.map().exit()));
        if (atExit && world.enemiesCleared()) {
            int lives = world.players().stream().mapToInt(Player::lives).sum();
            world.addScore(ScoreCalculator.winBonus(lives, world.secondsLeft()));
            world.announce("Green Garden berhasil diselamatkan!");
            return Optional.of(GameState.WIN);
        }
        return Optional.empty();
    }
}
