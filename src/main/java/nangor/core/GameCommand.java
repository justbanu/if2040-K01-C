package nangor.core;

/** Commands carry intent only; only the game thread executes them. */
public interface GameCommand {
    void execute(GameEngine engine);

    record Move(Direction direction) implements GameCommand {
        @Override public void execute(GameEngine engine) { engine.move(direction); }
    }
    record Select(BombType type) implements GameCommand {
        @Override public void execute(GameEngine engine) { engine.select(type); }
    }
    record ForPlayer(int index, GameCommand command) implements GameCommand {
        public ForPlayer {
            if (index < 0 || index > 1 || !(command instanceof Move || command instanceof Select ||
                    command == Action.PLACE || command == Action.DETONATE || command == Action.SHIELD))
                throw new IllegalArgumentException("Command pemain tidak valid");
        }
        @Override public void execute(GameEngine engine) { engine.forPlayer(index, command); }
    }
    enum Action implements GameCommand {
        START, HELP, BACK, EXIT, PLACE, DETONATE, SHIELD, PAUSE, RESTART, INVALID;
        @Override public void execute(GameEngine engine) { engine.action(this); }
    }
}
