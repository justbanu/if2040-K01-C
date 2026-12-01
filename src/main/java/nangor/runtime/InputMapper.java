package nangor.runtime;

import nangor.core.BombType;
import nangor.core.Direction;
import nangor.core.GameCommand;
import nangor.core.GameState;
import nangor.core.MenuOption;

/**
 * Pelengkap {@link KeyBindings}: menu bernomor 1-6 dengan navigasi W/S + Enter, navigasi menu pause, dan tombol
 * pemain kedua pada mode co-op. Selebihnya didelegasikan ke KeyBindings tanpa mengubahnya.
 *
 * <p>Pemain 2: panah atau I J K L (gerak), Enter atau U (pasang bomb), 7/8/9 atau Y/O/H (pilih Normal/Pumped/Remote), M (detonate).
 */
public final class InputMapper {
    private InputMapper() { }

    public static GameCommand decode(int key, GameState state, boolean coop) {
        if (key == KeyBindings.EOF || key == KeyBindings.CTRL_C) return GameCommand.Action.EXIT;
        int c = key >= KeyBindings.UP && key <= KeyBindings.LEFT ? key : Character.toLowerCase(key);
        switch (state) {
            case MENU -> {
                if (c >= '1' && c < '1' + MenuOption.values().length) return new ExtraCommands.Menu(MenuOption.values()[c - '1']);
                GameCommand nav = navigation(c);
                if (nav != null) return nav;
                return switch (c) {
                    case 'h' -> GameCommand.Action.HELP;
                    case 'q' -> GameCommand.Action.EXIT;
                    default -> GameCommand.Action.INVALID;
                };
            }
            case PAUSED -> {
                GameCommand nav = navigation(c);
                if (nav != null) return nav;
            }
            case WIN, LOSE -> {
                if (c == '\r' || c == '\n') return ExtraCommands.Confirm.INSTANCE;
            }
            case PLAYING -> {
                if (coop) {
                    GameCommand p2 = playerTwo(c);
                    if (p2 != null) return p2;
                }
            }
            default -> { }
        }
        return KeyBindings.decode(key, state);
    }

    private static GameCommand navigation(int c) {
        return switch (c) {
            case 'w', KeyBindings.UP -> new ExtraCommands.Navigate(-1);
            case 's', KeyBindings.DOWN -> new ExtraCommands.Navigate(1);
            case '\r', '\n' -> ExtraCommands.Confirm.INSTANCE;
            default -> null;
        };
    }

    private static GameCommand playerTwo(int c) {
        return switch (c) {
            case 'i', KeyBindings.UP -> new ExtraCommands.PlayerMove(1, Direction.UP);
            case 'k', KeyBindings.DOWN -> new ExtraCommands.PlayerMove(1, Direction.DOWN);
            case 'j', KeyBindings.LEFT -> new ExtraCommands.PlayerMove(1, Direction.LEFT);
            case 'l', KeyBindings.RIGHT -> new ExtraCommands.PlayerMove(1, Direction.RIGHT);
            case 'u', '\r', '\n' -> new ExtraCommands.PlayerPlace(1);
            case 'y', '7' -> new ExtraCommands.PlayerSelect(1, BombType.NORMAL);
            case 'o', '8' -> new ExtraCommands.PlayerSelect(1, BombType.PUMPED);
            case 'h', '9' -> new ExtraCommands.PlayerSelect(1, BombType.REMOTE);
            case 'm' -> new ExtraCommands.PlayerDetonate(1);
            default -> null;
        };
    }
}
