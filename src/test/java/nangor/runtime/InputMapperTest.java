package nangor.runtime;

import static org.junit.jupiter.api.Assertions.*;

import nangor.core.BombType;
import nangor.core.Direction;
import nangor.core.GameCommand;
import nangor.core.GameState;
import nangor.core.MenuOption;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class InputMapperTest {
    private static GameCommand d(int key, GameState s, boolean coop) { return InputMapper.decode(key, s, coop); }

    @ParameterizedTest @ValueSource(chars = {'1', '2', '3', '4', '5', '6'})
    void menuNumbersChooseOptions(char c) {
        assertEquals(new ExtraCommands.Menu(MenuOption.values()[c - '1']), d(c, GameState.MENU, false));
    }

    @Test void menuNavigationAndConfirm() {
        assertEquals(new ExtraCommands.Navigate(-1), d('w', GameState.MENU, false));
        assertEquals(new ExtraCommands.Navigate(1), d(KeyBindings.DOWN, GameState.MENU, false));
        assertSame(ExtraCommands.Confirm.INSTANCE, d('\n', GameState.MENU, false));
        assertSame(ExtraCommands.Confirm.INSTANCE, d('\r', GameState.MENU, false));
    }

    @Test void menuShortcutsAndInvalid() {
        assertSame(GameCommand.Action.HELP, d('h', GameState.MENU, false));
        assertSame(GameCommand.Action.EXIT, d('q', GameState.MENU, false));
        assertSame(GameCommand.Action.INVALID, d('z', GameState.MENU, false));
        assertSame(GameCommand.Action.INVALID, d('7', GameState.MENU, false));
    }

    @Test void uppercaseIsTreatedAsLowercase() {
        assertEquals(new GameCommand.Move(Direction.UP), d('W', GameState.PLAYING, false));
    }

    @Test void playerOneKeysDelegateToTeamBindings() {
        assertEquals(new GameCommand.Move(Direction.LEFT), d('a', GameState.PLAYING, false));
        assertEquals(new GameCommand.Move(Direction.RIGHT), d(KeyBindings.RIGHT, GameState.PLAYING, false));
        assertSame(GameCommand.Action.PLACE, d(' ', GameState.PLAYING, false));
        assertEquals(new GameCommand.Select(BombType.PUMPED), d('e', GameState.PLAYING, false));
        assertSame(GameCommand.Action.DETONATE, d('q', GameState.PLAYING, false));
        assertSame(GameCommand.Action.PAUSE, d('p', GameState.PLAYING, false));
    }

    @Test void playerTwoOnlyActiveInCoop() {
        assertSame(GameCommand.Action.INVALID, d('j', GameState.PLAYING, false));
        assertEquals(new ExtraCommands.PlayerMove(1, Direction.LEFT), d('j', GameState.PLAYING, true));
        assertEquals(new ExtraCommands.PlayerMove(1, Direction.UP), d(KeyBindings.UP, GameState.PLAYING, true));
        assertEquals(new ExtraCommands.PlayerPlace(1), d('u', GameState.PLAYING, true));
        assertEquals(new ExtraCommands.PlayerSelect(1, BombType.REMOTE), d('9', GameState.PLAYING, true));
        assertEquals(new ExtraCommands.PlayerDetonate(1), d('m', GameState.PLAYING, true));
    }

    @Test void playerOneKeepsWasdInCoop() {
        assertEquals(new GameCommand.Move(Direction.DOWN), d('s', GameState.PLAYING, true));
        assertEquals(new GameCommand.Select(BombType.NORMAL), d('1', GameState.PLAYING, true));
    }

    @Test void pauseMenuNavigates() {
        assertEquals(new ExtraCommands.Navigate(1), d('s', GameState.PAUSED, false));
        assertSame(ExtraCommands.Confirm.INSTANCE, d('\n', GameState.PAUSED, false));
        assertSame(GameCommand.Action.RESTART, d('r', GameState.PAUSED, false));
        assertSame(GameCommand.Action.BACK, d('m', GameState.PAUSED, false));
    }

    @Test void gameOverKeys() {
        assertSame(GameCommand.Action.RESTART, d('r', GameState.WIN, false));
        assertSame(GameCommand.Action.BACK, d('m', GameState.LOSE, false));
        assertSame(ExtraCommands.Confirm.INSTANCE, d('\n', GameState.LOSE, false));
    }

    @Test void helpReturnsOnAnyKey() { assertSame(GameCommand.Action.BACK, d('x', GameState.HELP, false)); }

    @Test void eofAndCtrlCExit() {
        assertSame(GameCommand.Action.EXIT, d(KeyBindings.EOF, GameState.PLAYING, false));
        assertSame(GameCommand.Action.EXIT, d(KeyBindings.CTRL_C, GameState.MENU, true));
    }
}
