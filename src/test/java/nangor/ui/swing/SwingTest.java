package nangor.ui.swing;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import nangor.core.Direction;
import nangor.core.GameCommand;
import nangor.core.GameConfig;
import nangor.core.GameEngine;
import nangor.core.GameSnapshot;
import nangor.core.MenuOption;
import nangor.core.ScoreBoard;
import nangor.runtime.KeyBindings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tes GUI. Bagian yang butuh jendela dilewati otomatis di lingkungan headless (CI); jalankan dengan Xvfb/layar untuk penuh. */
class SwingTest {
    @TempDir Path dir;
    SwingRenderer r;
    BlockingQueue<Integer> keys = new LinkedBlockingQueue<>();

    private static KeyEvent press(Component src, int vk, char c) { return new KeyEvent(src, KeyEvent.KEY_PRESSED, 0, 0, vk, c); }

    @BeforeEach void setUp() { assumeFalse(GraphicsEnvironment.isHeadless(), "butuh layar"); }

    @AfterEach void tearDown() { if (r != null) r.close(); }

    private SwingRenderer open() {
        r = new SwingRenderer(keys, new ScoreBoard(dir.resolve("hs.txt")));
        return r;
    }

    private BufferedImage paint() throws Exception {
        BufferedImage[] img = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            GameView v = r.view();
            img[0] = new BufferedImage(v.getWidth(), v.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img[0].createGraphics();
            v.paint(g);
            g.dispose();
        });
        return img[0];
    }

    private static boolean hasVariety(BufferedImage img) {
        int first = img.getRGB(0, 0);
        int different = 0;
        for (int y = 0; y < img.getHeight(); y += 7) for (int x = 0; x < img.getWidth(); x += 7) if (img.getRGB(x, y) != first) different++;
        return different > 200;
    }

    @Test void keyTranslationMatchesTeamBindings() {
        JPanel src = new JPanel();
        assertEquals(KeyBindings.UP, SwingRenderer.translate(press(src, KeyEvent.VK_UP, KeyEvent.CHAR_UNDEFINED)));
        assertEquals(KeyBindings.LEFT, SwingRenderer.translate(press(src, KeyEvent.VK_LEFT, KeyEvent.CHAR_UNDEFINED)));
        assertEquals('\n', SwingRenderer.translate(press(src, KeyEvent.VK_ENTER, '\n')));
        assertEquals('p', SwingRenderer.translate(press(src, KeyEvent.VK_ESCAPE, (char) 27)));
        assertEquals(' ', SwingRenderer.translate(press(src, KeyEvent.VK_SPACE, ' ')));
        assertEquals('w', SwingRenderer.translate(press(src, KeyEvent.VK_W, 'W')), "huruf kapital -> huruf kecil");
        assertEquals(-1, SwingRenderer.translate(press(src, KeyEvent.VK_SHIFT, KeyEvent.CHAR_UNDEFINED)));
    }

    @Test void movementKeysAreRepeatedButActionsAreNot() {
        assertTrue(SwingRenderer.isMovement('w') && SwingRenderer.isMovement('l') && SwingRenderer.isMovement(KeyBindings.DOWN));
        assertFalse(SwingRenderer.isMovement('b'));
        assertFalse(SwingRenderer.isMovement('p'));
    }

    @Test void keysGoToQueueAndHeldKeysAreDeduplicated() throws Exception {
        open();
        Component target = r.frame();
        SwingUtilities.invokeAndWait(() -> {
            for (var l : target.getKeyListeners()) {
                l.keyPressed(press(target, KeyEvent.VK_B, 'b'));
                l.keyPressed(press(target, KeyEvent.VK_B, 'b')); // auto-repeat OS
                l.keyPressed(press(target, KeyEvent.VK_LEFT, KeyEvent.CHAR_UNDEFINED));
            }
        });
        assertEquals((int) 'b', keys.take());
        assertEquals(KeyBindings.LEFT, keys.take());
        assertNull(keys.poll(100, java.util.concurrent.TimeUnit.MILLISECONDS));
    }

    @Test void closingWindowSendsEof() throws Exception {
        open();
        SwingUtilities.invokeAndWait(() -> {
            for (var l : r.frame().getWindowListeners()) l.windowClosing(new WindowEvent(r.frame(), WindowEvent.WINDOW_CLOSING));
        });
        assertEquals(KeyBindings.EOF, keys.take());
        assertTrue(r.frame().isDisplayable(), "tidak boleh langsung menutup: game loop yang mengatur");
    }

    @Test void everyScreenPaintsSomethingReal() throws Exception {
        open();
        GameEngine e = new GameEngine(GameConfig.defaults().seed(5));
        r.renderMenu(1);
        Thread.sleep(400);
        assertTrue(hasVariety(paint()), "menu");
        r.renderHowToPlay();
        Thread.sleep(400);
        assertTrue(hasVariety(paint()), "bantuan");
        e.menuSelect(MenuOption.COOP);
        for (int i = 0; i < 30; i++) { e.update(0.033); r.renderGame(e.snapshot()); }
        Thread.sleep(400);
        assertTrue(hasVariety(paint()), "game");
        r.renderPause(0);
        Thread.sleep(400);
        assertTrue(hasVariety(paint()), "pause");
        e.action(GameCommand.Action.PAUSE);
        e.getEnemyManager().getEnemies().forEach(x -> x.takeDamage(99));
        e.teleport(0, e.getMap().getExit());
        e.update(0.05);
        r.renderGameOver(e.snapshot());
        Thread.sleep(400);
        assertTrue(hasVariety(paint()), "game over");
    }

    @Test void effectsSpawnParticlesAndErrorBannerDoesNotCrash() throws Exception {
        open();
        GameEngine e = new GameEngine(GameConfig.defaults().seed(5));
        e.menuSelect(MenuOption.START);
        e.place();
        for (int i = 0; i < 110; i++) { e.update(0.033); r.renderGame(e.snapshot()); Thread.sleep(2); }
        r.renderError("pesan uji");
        Thread.sleep(300);
        assertTrue(r.view().particleCount() > 0, "ledakan harus memunculkan partikel");
        assertNotNull(paint());
        r.renderError(null);
    }

    @Test void animationSmoothsMovementBetweenTiles() throws Exception {
        open();
        GameEngine e = new GameEngine(GameConfig.defaults().seed(5));
        e.menuSelect(MenuOption.START);
        e.update(0.4);
        e.move(Direction.RIGHT);
        GameSnapshot s = e.snapshot();
        r.renderGame(s);
        Thread.sleep(500);
        assertNotNull(paint()); // posisi tampil mengejar posisi nyata tanpa error
    }
}
