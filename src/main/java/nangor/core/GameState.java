package nangor.core;

public enum GameState {
    MENU, HELP, PLAYING, PAUSED, WIN, LOSE, EXIT;

    public boolean isOver() { return this == WIN || this == LOSE; }

    public boolean offersRestart() { return this == PAUSED || isOver(); }

    public GameState after(GameCommand.Action action) {
        if (action == GameCommand.Action.EXIT) return EXIT;
        return switch (this) {
            case MENU -> switch (action) {
                case START -> PLAYING;
                case HELP -> HELP;
                default -> null;
            };
            case HELP -> action == GameCommand.Action.BACK ? MENU : null;
            case PLAYING -> action == GameCommand.Action.PAUSE ? PAUSED : null;
            case PAUSED -> switch (action) {
                case PAUSE, RESTART -> PLAYING;
                case BACK -> MENU;
                default -> null;
            };
            case WIN, LOSE -> switch (action) {
                case RESTART -> PLAYING;
                case BACK -> MENU;
                default -> null;
            };
            case EXIT -> null;
        };
    }
}
