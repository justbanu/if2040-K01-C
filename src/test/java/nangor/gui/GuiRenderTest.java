package nangor.gui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Random;
import javax.swing.SwingUtilities;
import nangor.core.GameCommand;
import nangor.core.GameEngine;
import nangor.core.map.MapLoader;
import org.junit.jupiter.api.Test;

class GuiRenderTest {
    @Test
    void assetsLoadAndArenaPaintsHeadless() throws Exception {
        GameAssets.preload();
        GameEngine engine = new GameEngine(MapLoader.load(Path.of("config")), new Random(17), () -> 0);
        engine.configure(true, true);
        engine.accept(GameCommand.Action.START);
        SwingUtilities.invokeAndWait(() -> {
            SwingRenderer renderer = new SwingRenderer();
            renderer.setSize(756, 540);
            renderer.render(engine.snapshot());
            BufferedImage image = new BufferedImage(756, 540, BufferedImage.TYPE_INT_RGB);
            var graphics = image.createGraphics();
            renderer.paint(graphics);
            graphics.dispose();
            assertTrue(image.getRGB(378, 20) != Theme.BG.getRGB());
        });
    }

    @Test
    void randomLayoutInEditorCanBeUndone() throws Exception {
        MapDraft draft = new MapDraft(MapLoader.load(Path.of("config")));
        var before = draft.rows();
        draft.replace(nangor.core.map.generator.RandomMapGenerator.generate(5,
                nangor.core.map.generator.Difficulty.HARD));
        draft.validate();
        draft.undo();
        org.junit.jupiter.api.Assertions.assertEquals(before, draft.rows());
    }

    @Test
    void editorDraftRoundTripsTheDefaultMap() throws Exception {
        new MapDraft(MapLoader.load(Path.of("config"))).validate();
    }
}
