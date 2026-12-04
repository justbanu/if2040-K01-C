package nangor.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import nangor.audio.SoundPlayer;
import nangor.core.GameEngine;
import nangor.core.GameState;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.runtime.CommandQueue;
import nangor.runtime.MapRotation;
import org.junit.jupiter.api.Test;

class TerminalGameTest {
    @Test
    void menuTogglesModesThenPlaysAndExits() throws Exception {
        MapDefinition original = MapLoader.load(Path.of("config"));
        MapRotation maps = new MapRotation(original, new MapRotation.Choice(MapRotation.ORIGINAL_NAME, original), 17);
        SoundPlayer sound = new SoundPlayer(pcm -> { }, true);
        GameEngine engine = new GameEngine(original, new Random(17), System::nanoTime);
        engine.configure(false, true);
        CommandQueue<Integer> queue = new CommandQueue<>(16);
        StringWriter screen = new StringWriter();
        TerminalRenderer renderer = new TerminalRenderer(new PrintWriter(screen), false,
                () -> new TerminalRenderer.MenuInfo(engine.cooperative(), engine.kickEnabled(), List.of(900),
                        maps.current().name(), sound.enabled()));
        TerminalGame game = new TerminalGame(engine, queue, renderer, maps, sound);

        game.handle('k');
        game.handle('c');
        assertFalse(engine.kickEnabled());
        assertTrue(engine.cooperative());
        game.handle('s');
        assertFalse(sound.enabled());
        game.handle('g');
        assertEquals("acak mudah", maps.current().name());
        game.handle('1');
        assertEquals(GameState.PLAYING, engine.state());
        queue.put(-1);
        game.run();
        assertEquals(GameState.EXIT, engine.state());
        sound.close();
    }

    @Test
    void screensFitEightyColumns() throws Exception {
        GameEngine engine = new GameEngine(MapLoader.load(Path.of("config")), new Random(17), () -> 0);
        var info = new TerminalRenderer.MenuInfo(true, true, List.of(5000, 4000, 3000, 2000, 1000),
                MapRotation.ORIGINAL_NAME, true);
        for (int key : new int[] {0, '2', 'x', '1', 'p'}) {
            if (key != 0) {
                engine.accept(nangor.runtime.KeyBindings.decode(key, engine.state()));
            }
            TerminalRenderer.text(engine.snapshot(), info).lines()
                    .forEach(line -> assertTrue(line.length() <= 80, line));
        }
        assertEquals(GameState.PAUSED, engine.state());
    }
}
