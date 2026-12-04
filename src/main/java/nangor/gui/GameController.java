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
import nangor.audio.SoundPlayer;
import nangor.core.bomb.BombType;
import nangor.core.map.Direction;
import nangor.core.GameCommand;
import nangor.core.GameEngine;
import nangor.core.GameState;
import nangor.runtime.HighScoreRecorder;
import nangor.runtime.LoopGroup;
import nangor.core.map.MapDefinition;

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
    private final HighScoreRecorder scores;
    private final SoundPlayer sound;
    private LoopGroup loops;
    private java.util.List<Integer> displayedScores;

    GameController(GameWindow view, MapDefinition map, long seed, HighScoreRecorder scores, SoundPlayer sound) {
        this.sound = sound; this.scores = scores; this.view = view; this.original = map; this.map = map; this.seed = seed;
        timer = new Timer(20, event -> frame());
    }

    void startLoop() { timer.start(); }
    void close() { timer.stop(); clearInput(); stopSimulation(); scores.close(); sound.close(); }

    java.util.List<Integer> highScores() { return scores.top(); }

    private void stopSimulation() {
        if (loops != null) { loops.close(); loops = null; }
    }

    private void clearInput() { held.clear(); pressed.clear(); }

    void focusLost() {
        clearInput();
        if (engine != null && engine.state() == GameState.PLAYING) command(GameCommand.Action.PAUSE);
    }

    void openMenu() { view.fadeToMenu(System.nanoTime()); }

    void returnToIntro() { clearInput(); view.showIntro(); }

    void editMap() { view.editMap(map, this::selectMap); }

    private void selectMap(MapDefinition selected) { useMap("kreasi pemain", selected); }

    void useMap(String name, MapDefinition selected) {
        map = selected; view.setMapName("Map: " + name);
    }

    void toggleSound() { view.showSound(sound.toggle()); }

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
        clearInput(); stopSimulation();
        engine = new GameEngine(map, new Random(seed), System::nanoTime);
        engine.events().subscribe(scores);
        engine.events().subscribe(sound);
        engine.configure(view.cooperative(), view.bombKick()); engine.accept(GameCommand.Action.START);
        if (engine.state() == GameState.MENU) {
            String reason = engine.snapshot().message(); engine = null;
            view.showError("Map tidak mendukung mode ini", reason);
            return;
        }
        loops = LoopGroup.simulation(engine);
        view.showGame(engine.snapshot());
    }

    void backToMenu() {
        clearInput();
        if (engine != null) {
            if (engine.state() == GameState.PLAYING) engine.accept(GameCommand.Action.PAUSE);
            engine.accept(GameCommand.Action.BACK);
        }
        stopSimulation(); engine = null;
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
        engine.accept(command);
        if (engine.state() != GameState.PLAYING) held.clear();
        renderEngine();
    }

    void frame() {
        view.showHighScores(scores.top());
        if (view.advanceAnimations(System.nanoTime())) return;
        if (engine == null || engine.state() == GameState.MENU) return;
        if (loops != null && loops.failure().isPresent()) {
            String reason = String.valueOf(loops.failure().get().getMessage());
            backToMenu(); view.showError("Permainan berhenti karena galat", reason);
            return;
        }
        if (engine.state() != GameState.PLAYING && engine == displayedEngine && engine.state() == displayedState
                && scores.top().equals(displayedScores)) return;
        if (engine.state() == GameState.PLAYING) {
            moveHeld(0, new int[]{KeyEvent.VK_W, KeyEvent.VK_D, KeyEvent.VK_S, KeyEvent.VK_A});
            if (engine.cooperative()) moveHeld(1, new int[]{KeyEvent.VK_UP, KeyEvent.VK_RIGHT, KeyEvent.VK_DOWN, KeyEvent.VK_LEFT});
        }
        renderEngine();
    }

    private void renderEngine() {
        displayedScores = scores.top(); view.render(engine.snapshot()); displayedEngine = engine; displayedState = engine.state();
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
        bind(input, KeyEvent.VK_M, false, this::toggleSound);
        bind(input, KeyEvent.VK_P, false, () -> command(GameCommand.Action.PAUSE));
        bind(input, KeyEvent.VK_ESCAPE, false, () -> command(GameCommand.Action.PAUSE));
        bindPlayer(input, KeyEvent.VK_SPACE, 0, GameCommand.BombAction.PLACE);
        bindPlayer(input, KeyEvent.VK_Q, 0, GameCommand.BombAction.DETONATE);
        bindPlayer(input, KeyEvent.VK_SHIFT, 0, GameCommand.BombAction.SHIELD);
        bindPlayer(input, KeyEvent.VK_ENTER, 1, GameCommand.BombAction.PLACE);
        bindPlayer(input, KeyEvent.VK_SLASH, 1, GameCommand.BombAction.DETONATE);
        bindPlayer(input, KeyEvent.VK_CONTROL, 1, GameCommand.BombAction.SHIELD);
        bindPlayer(input, KeyEvent.VK_B, 0, GameCommand.BombAction.PLACE);
        bindPlayer(input, KeyEvent.VK_E, 0, new GameCommand.Select(BombType.PUMPED));
        int[] p1 = {KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3}, p2 = {KeyEvent.VK_J, KeyEvent.VK_K, KeyEvent.VK_L};
        for (int i = 0; i < BombType.values().length; i++) {
            bindPlayer(input, p1[i], 0, new GameCommand.Select(BombType.values()[i]));
            bindPlayer(input, p2[i], 1, new GameCommand.Select(BombType.values()[i]));
        }
    }

    private void bindPlayer(JPanel input, int key, int player, GameCommand.PlayerCommand command) {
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
