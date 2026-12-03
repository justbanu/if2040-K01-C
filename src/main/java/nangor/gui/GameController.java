package nangor.gui;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import nangor.core.BombType;
import nangor.core.Direction;
import nangor.core.GameCommand;
import nangor.core.GameEngine;
import nangor.core.GameState;
import nangor.core.MapDefinition;

public final class GameController {
    private final GameWindow view;
    private final MapDefinition original;
    private MapDefinition map;
    private final long seed;
    private GameEngine engine;
    private GameEngine displayedEngine;
    private GameState displayedState;
    private final Set<Integer> held = new HashSet<>();
    private final Set<Integer> pressed = new HashSet<>();
    private final Timer timer;

    GameController(GameWindow view, MapDefinition map, long seed) {
        this.view = view; this.original = map; this.map = map; this.seed = seed;
        timer = new Timer(20, event -> frame());
    }

    void startLoop() { timer.start(); }
    void close() { timer.stop(); clearInput(); }

    private void clearInput() { held.clear(); pressed.clear(); }

    void focusLost() {
        clearInput();
        if (engine != null && engine.state() == GameState.PLAYING) command(GameCommand.Action.PAUSE);
    }

    void openMenu() { view.fadeToMenu(System.nanoTime()); }

    void returnToIntro() { clearInput(); view.showIntro(); }

    void editMap() { view.editMap(map, this::selectMap); }

    private void selectMap(MapDefinition selected) {
        map = selected; view.setMapName("Map: kreasi pemain");
    }

    void resetMap() { map = original; view.setMapName("Map: Green Garden asli"); }

    void cycleBomb(int player, int delta) {
        if (engine == null || engine.state() != GameState.PLAYING) return;
        var players = engine.snapshot().players();
        if (player < 0 || player >= players.size() || players.get(player).lives() <= 0) return;
        var actor = players.get(player); BombType[] types = BombType.values();
        int next = Math.floorMod(actor.selected().ordinal() + delta, types.length);
        if (types[next] == BombType.REMOTE && !actor.remote()) next = Math.floorMod(next + delta, types.length);
        command(new GameCommand.ForPlayer(player, new GameCommand.Select(types[next])));
    }

    void startGame() {
        clearInput(); engine = new GameEngine(map, new Random(seed), System::nanoTime);
        try {
            engine.configure(view.cooperative(), view.bombKick()); engine.accept(GameCommand.Action.START);
            view.showGame(engine.snapshot());
        } catch (IllegalArgumentException e) {
            engine = null; view.showError("Map tidak mendukung mode ini", e.getMessage());
        }
    }

    void backToMenu() {
        clearInput();
        if (engine != null) {
            if (engine.state() == GameState.PLAYING) engine.accept(GameCommand.Action.PAUSE);
            engine.accept(GameCommand.Action.BACK);
        }
        view.showMenu();
    }

    void restart() {
        held.clear();
        if (engine != null && (engine.state() == GameState.PAUSED || engine.state() == GameState.WIN || engine.state() == GameState.LOSE))
            view.resetGameplayAnimation();
        command(GameCommand.Action.RESTART);
    }

    void help() {
        held.clear();
        if (engine != null && engine.state() == GameState.PLAYING) command(GameCommand.Action.PAUSE);
        view.showHelp();
    }

    void command(GameCommand command) {
        if (engine == null) return;
        engine.pulse(); engine.accept(command);
        if (engine.state() != GameState.PLAYING) held.clear();
        renderEngine();
    }

    void frame() {
        if (view.advanceAnimations(System.nanoTime())) return;
        if (engine == null || engine.state() == GameState.MENU) return;
        if (engine.state() != GameState.PLAYING && engine == displayedEngine && engine.state() == displayedState) return;
        engine.pulse();
        if (engine.state() == GameState.PLAYING) {
            moveHeld(0, new int[]{KeyEvent.VK_W, KeyEvent.VK_D, KeyEvent.VK_S, KeyEvent.VK_A});
            if (engine.cooperative()) moveHeld(1, new int[]{KeyEvent.VK_UP, KeyEvent.VK_RIGHT, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT});
        }
        renderEngine();
    }

    private void renderEngine() {
        view.render(engine.snapshot()); displayedEngine = engine; displayedState = engine.state();
    }

    private void moveHeld(int player, int[] keys) {
        Direction[] directions = {Direction.UP, Direction.RIGHT, Direction.DOWN, Direction.LEFT};
        for (int i = 0; i < keys.length; i++) if (held.contains(keys[i])) {
            engine.accept(new GameCommand.ForPlayer(player, new GameCommand.Move(directions[i]))); break;
        }
    }

    void bindKeys(JPanel input) {
        int[] keys = {KeyEvent.VK_W, KeyEvent.VK_A, KeyEvent.VK_S, KeyEvent.VK_D,
                KeyEvent.VK_UP, KeyEvent.VK_RIGHT, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT};
        for (int key : keys) {
            bind(input, key, false, () -> { if (engine != null && engine.state() == GameState.PLAYING) held.add(key); });
            bind(input, key, true, () -> held.remove(key));
        }
        bind(input, KeyEvent.VK_P, false, () -> command(GameCommand.Action.PAUSE));
        bind(input, KeyEvent.VK_ESCAPE, false, () -> command(GameCommand.Action.PAUSE));
        bindPlayer(input, KeyEvent.VK_SPACE, 0, GameCommand.Action.PLACE);
        bindPlayer(input, KeyEvent.VK_Q, 0, GameCommand.Action.DETONATE);
        bindPlayer(input, KeyEvent.VK_SHIFT, 0, GameCommand.Action.SHIELD);
        bindPlayer(input, KeyEvent.VK_ENTER, 1, GameCommand.Action.PLACE);
        bindPlayer(input, KeyEvent.VK_SLASH, 1, GameCommand.Action.DETONATE);
        bindPlayer(input, KeyEvent.VK_CONTROL, 1, GameCommand.Action.SHIELD);
        int[] p1 = {KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3}, p2 = {KeyEvent.VK_J, KeyEvent.VK_K, KeyEvent.VK_L};
        for (int i = 0; i < BombType.values().length; i++) {
            bindPlayer(input, p1[i], 0, new GameCommand.Select(BombType.values()[i]));
            bindPlayer(input, p2[i], 1, new GameCommand.Select(BombType.values()[i]));
        }
    }

    private void bindPlayer(JPanel input, int key, int player, GameCommand command) {
        bind(input, key, false, () -> {
            if (engine != null && engine.state() == GameState.PLAYING) command(new GameCommand.ForPlayer(player, command));
        });
    }

    private void bind(JPanel input, int key, boolean release, Runnable action) {
        String name = key + ":" + release;
        // Shield modifiers must not interrupt held movement keys.
        int[] modifiers = {0, KeyEvent.SHIFT_DOWN_MASK, KeyEvent.CTRL_DOWN_MASK, KeyEvent.SHIFT_DOWN_MASK | KeyEvent.CTRL_DOWN_MASK};
        for (int modifier : modifiers) input.getInputMap(JPanel.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key, modifier, release), name);
        input.getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) {
                if (release) pressed.remove(key);
                else if (!held.contains(key) && !pressed.add(key)) return;
                action.run();
            }
        });
        if (!release) {
            String releaseName = key + ":true";
            for (int modifier : modifiers) input.getInputMap(JPanel.WHEN_IN_FOCUSED_WINDOW)
                    .put(KeyStroke.getKeyStroke(key, modifier, true), releaseName);
            input.getActionMap().put(releaseName, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent event) { pressed.remove(key); held.remove(key); }
            });
        }
    }
}
