package nangor.core;

/** State pattern: setiap kondisi permainan menentukan sendiri aksi menu yang sah. */
public enum GameState {
    MENU {
        @Override void handle(GameCommand.Action action, GameFlow flow) {
            switch (action) {
                case START -> flow.startSession();
                case HELP -> flow.showHelp();
                case BACK -> flow.returnToMenu();
                default -> common(action, flow);
            }
        }
    },
    HELP {
        @Override void handle(GameCommand.Action action, GameFlow flow) {
            if (action == GameCommand.Action.BACK) {
                flow.returnToMenu();
            } else {
                common(action, flow);
            }
        }
    },
    PLAYING {
        @Override void handle(GameCommand.Action action, GameFlow flow) {
            if (action == GameCommand.Action.PAUSE) {
                flow.pause();
            } else {
                common(action, flow);
            }
        }
    },
    PAUSED {
        @Override void handle(GameCommand.Action action, GameFlow flow) {
            switch (action) {
                case PAUSE -> flow.resume();
                case RESTART -> flow.startSession();
                case BACK -> flow.returnToMenu();
                default -> common(action, flow);
            }
        }
    },
    WIN {
        @Override void handle(GameCommand.Action action, GameFlow flow) { finished(action, flow); }
    },
    LOSE {
        @Override void handle(GameCommand.Action action, GameFlow flow) { finished(action, flow); }
    },
    EXIT {
        @Override void handle(GameCommand.Action action, GameFlow flow) { common(action, flow); }
    };

    abstract void handle(GameCommand.Action action, GameFlow flow);

    private static void finished(GameCommand.Action action, GameFlow flow) {
        switch (action) {
            case RESTART -> flow.startSession();
            case BACK -> flow.returnToMenu();
            default -> common(action, flow);
        }
    }

    private static void common(GameCommand.Action action, GameFlow flow) {
        if (action == GameCommand.Action.EXIT) {
            flow.exit();
        } else {
            flow.reject();
        }
    }
}
