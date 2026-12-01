package nangor.runtime;

import nangor.core.BombType;
import nangor.core.Direction;
import nangor.core.GameCommand;
import nangor.core.GameEngine;
import nangor.core.MenuOption;

/** Command tambahan untuk menu bernomor, navigasi, dan pemain kedua (B04 co-op). */
public final class ExtraCommands {
    private ExtraCommands() { }

    public record Menu(MenuOption option) implements GameCommand {
        @Override public void execute(GameEngine e) { e.menuSelect(option); }
    }

    public record Navigate(int delta) implements GameCommand {
        @Override public void execute(GameEngine e) { e.navigate(delta); }
    }

    public enum Confirm implements GameCommand {
        INSTANCE;
        @Override public void execute(GameEngine e) { e.confirm(); }
    }

    public record PlayerMove(int player, Direction direction) implements GameCommand {
        @Override public void execute(GameEngine e) { e.move(player, direction); }
    }

    public record PlayerPlace(int player) implements GameCommand {
        @Override public void execute(GameEngine e) { e.place(player); }
    }

    public record PlayerSelect(int player, BombType type) implements GameCommand {
        @Override public void execute(GameEngine e) { e.select(player, type); }
    }

    public record PlayerDetonate(int player) implements GameCommand {
        @Override public void execute(GameEngine e) { e.detonate(player); }
    }
}
