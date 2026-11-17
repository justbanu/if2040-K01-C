package nangor.core;

public interface GameCommand {
    void execute(GameEngine engine);

    record Move(Direction direction) implements GameCommand {
        public Move {
            java.util.Objects.requireNonNull(direction);
        }

        @Override public void execute(GameEngine engine) { engine.move(direction); }
    }

    record Select(BombType type) implements GameCommand {
        public Select {
            java.util.Objects.requireNonNull(type);
        }

        @Override public void execute(GameEngine engine) { engine.select(type); }
    }

    enum Action implements GameCommand {
        START, HELP, BACK, EXIT, PLACE, DETONATE, PAUSE, RESTART, INVALID;

        @Override public void execute(GameEngine engine) { engine.action(this); }
    }
}
