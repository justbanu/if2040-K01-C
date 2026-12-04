package nangor.core;

import java.util.Objects;
import nangor.core.bomb.BombType;
import nangor.core.map.Direction;

/** Command pattern: input hanya membawa niat; engine yang mengeksekusinya di bawah lock. */
public interface GameCommand {
    void execute(GameEngine engine);

    /** Perintah yang ditujukan kepada seorang pemain. */
    interface PlayerCommand extends GameCommand {
        void execute(GameEngine engine, int playerIndex);

        @Override
        default void execute(GameEngine engine) {
            execute(engine, 0);
        }
    }

    record Move(Direction direction) implements PlayerCommand {
        public Move {
            Objects.requireNonNull(direction);
        }

        @Override public void execute(GameEngine engine, int playerIndex) {
            engine.onPlayer(playerIndex, (actions, player) -> actions.move(player, direction));
        }
    }

    record Select(BombType type) implements PlayerCommand {
        public Select {
            Objects.requireNonNull(type);
        }

        @Override public void execute(GameEngine engine, int playerIndex) {
            engine.onPlayer(playerIndex, (actions, player) -> actions.select(player, type));
        }
    }

    enum BombAction implements PlayerCommand {
        PLACE, DETONATE, SHIELD;

        @Override public void execute(GameEngine engine, int playerIndex) {
            engine.onPlayer(playerIndex, (actions, player) -> {
                switch (this) {
                    case PLACE -> actions.placeBomb(player);
                    case DETONATE -> actions.detonate(player);
                    case SHIELD -> actions.shield(player);
                }
            });
        }
    }

    /** Perintah untuk pemain tertentu pada co-op. */
    record ForPlayer(int index, PlayerCommand command) implements GameCommand {
        public ForPlayer {
            Objects.requireNonNull(command);
            if (index < 0 || index > 1) {
                throw new IllegalArgumentException("Indeks pemain harus 0 atau 1");
            }
        }

        @Override public void execute(GameEngine engine) {
            command.execute(engine, index);
        }
    }

    /** Aksi menu dan alur permainan. */
    enum Action implements GameCommand {
        START, HELP, BACK, EXIT, PAUSE, RESTART, INVALID;

        @Override public void execute(GameEngine engine) {
            engine.menu(this);
        }
    }
}
