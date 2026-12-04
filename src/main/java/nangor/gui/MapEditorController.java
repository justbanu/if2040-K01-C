package nangor.gui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapValidationException;
import nangor.core.map.generator.Difficulty;
import nangor.core.map.generator.RandomMapGenerator;

final class MapEditorController {
    private final MapEditor view;
    private final Consumer<MapDefinition> apply;
    private MapDraft draft;
    private List<String> saved;

    MapEditorController(MapEditor view, MapDefinition map, Consumer<MapDefinition> apply) {
        this.view = view; this.apply = apply;
        draft = new MapDraft(map); saved = draft.rows();
    }

    void refresh() { view.render(draft.rows(), draft.canUndo(), !draft.rows().equals(saved)); }
    void paint(int x, int y, char tile) { draft.paint(x, y, tile); refresh(); }
    void undo() { draft.undo(); refresh(); }

    void randomize(Difficulty difficulty) {
        try {
            long seed = java.util.concurrent.ThreadLocalRandom.current().nextLong();
            draft.replace(RandomMapGenerator.generate(seed, difficulty));
            refresh();
        } catch (MapValidationException e) { view.showError(e); }
    }

    void validate() {
        try { draft.validate(); view.showStatus("Map valid: spawn, rute, power-up, dan exit dapat dicapai."); }
        catch (MapValidationException e) { view.showError(e); }
    }

    void save() {
        try {
            draft.validate();
            Path target = view.chooseSave();
            if (target == null || (Files.exists(target) && !view.confirmReplace())) return;
            draft.save(target); saved = draft.rows(); view.showStatus("Map disimpan: " + target.getFileName());
        } catch (IOException | MapValidationException e) { view.showError(e); }
    }

    void load() {
        if (!discard()) return;
        Path source = view.chooseLoad();
        if (source == null) return;
        try { draft = MapDraft.load(source); saved = draft.rows(); refresh(); }
        catch (IOException | MapValidationException e) { view.showError(e); }
    }

    void apply() {
        try { apply.accept(draft.validate()); view.dispose(); }
        catch (MapValidationException e) { view.showError(e); }
    }

    private boolean discard() { return draft.rows().equals(saved) || view.confirmDiscard(); }
    void close() { if (discard()) view.dispose(); }
}
