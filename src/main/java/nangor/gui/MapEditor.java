package nangor.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import nangor.core.map.MapDefinition;
import nangor.core.map.generator.Difficulty;

@SuppressWarnings("serial")
public final class MapEditor extends JDialog {
    private final MapEditorController controller;
    private final JButton[][] tiles = new JButton[MapDefinition.HEIGHT][MapDefinition.WIDTH];
    private final JLabel status = new JLabel("Pilih jenis tile, lalu klik arena. Tab dan Spasi juga bisa dipakai.");
    private final JComboBox<String> palette = new JComboBox<>();
    private final JButton undo = new JButton("Urungkan");

    public MapEditor(Window owner, MapDefinition map, Consumer<MapDefinition> apply) {
        super(owner, "Map Maker", ModalityType.APPLICATION_MODAL);
        controller = new MapEditorController(this, map, apply);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent event) { controller.close(); }
        });
        JPanel root = new JPanel(new BorderLayout(8, 8)); root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        root.setBackground(GameTheme.PAPER);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.setOpaque(false); GameTheme.button(undo);
        for (char tile : ".#DRPEBX+fsrh".toCharArray()) palette.addItem(tile + "  " + SwingRenderer.tileName(tile));
        palette.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public java.awt.Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof String text) label.setIcon(tileIcon(text.charAt(0), 24, 0, 0));
                return label;
            }
        });
        JLabel tileLabel = new JLabel("Jenis tile:"); tileLabel.setLabelFor(palette);
        controls.add(tileLabel); controls.add(palette); controls.add(undo);
        undo.addActionListener(event -> controller.undo());
        JComboBox<Difficulty> difficulty = new JComboBox<>(Difficulty.values());
        difficulty.setSelectedItem(Difficulty.NORMAL);
        difficulty.getAccessibleContext().setAccessibleName("Kesulitan map acak");
        controls.add(difficulty);
        addButton(controls, "Map acak", () -> controller.randomize((Difficulty) difficulty.getSelectedItem()));
        root.add(controls, BorderLayout.NORTH);
        JPanel grid = new JPanel(new GridLayout(MapDefinition.HEIGHT, MapDefinition.WIDTH, 1, 1));
        for (int y = 0; y < MapDefinition.HEIGHT; y++) for (int x = 0; x < MapDefinition.WIDTH; x++) {
            int column = x, row = y;
            JButton button = new JButton(); GameTheme.button(button);
            button.setBorder(BorderFactory.createLineBorder(GameTheme.FOREST, 1));
            button.setPreferredSize(new java.awt.Dimension(44, 40));
            button.addActionListener(event -> {
                controller.paint(column, row, ((String) palette.getSelectedItem()).charAt(0));
            });
            button.setEnabled(x > 0 && y > 0 && x < MapDefinition.WIDTH - 1 && y < MapDefinition.HEIGHT - 1);
            tiles[y][x] = button; grid.add(button);
        }
        root.add(new JScrollPane(grid), BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout(4, 4)); footer.add(status, BorderLayout.NORTH);
        footer.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.setOpaque(false);
        addButton(actions, "Validasi", controller::validate);
        addButton(actions, "Simpan map", controller::save);
        addButton(actions, "Muat map", controller::load);
        addButton(actions, "Pakai map", controller::apply);
        addButton(actions, "Tutup", controller::close);
        footer.add(actions, BorderLayout.CENTER);
        footer.add(new JLabel("Wajib: 1 P, 5 E, 1 B, 1 X, minimal 1 D/R/r. Rute enemy dibuat otomatis."), BorderLayout.SOUTH);
        root.add(footer, BorderLayout.SOUTH); setContentPane(root);
        getRootPane().registerKeyboardAction(event -> controller.close(), KeyStroke.getKeyStroke("ESCAPE"), JPanel.WHEN_IN_FOCUSED_WINDOW);
        controller.refresh(); pack(); setSize(Math.max(760, getWidth()), Math.max(580, getHeight()));
        setLocationRelativeTo(owner);
    }

    void render(List<String> rows, boolean canUndo, boolean dirty) {
        for (int y = 0; y < tiles.length; y++) for (int x = 0; x < tiles[y].length; x++) {
            char tile = rows.get(y).charAt(x); JButton button = tiles[y][x];
            button.setText(""); button.setIcon(tileIcon(tile, 34, x, y));
            button.setDisabledIcon(button.getIcon()); button.setBackground(GameTheme.PAPER);
            String name = "Kolom " + (x + 1) + ", baris " + (y + 1) + ": " + SwingRenderer.tileName(tile);
            button.setToolTipText(name); button.getAccessibleContext().setAccessibleName(name);
        }
        undo.setEnabled(canUndo);
        status.setText(dirty ? "Ada perubahan map yang belum disimpan." : "Map belum diubah.");
    }
    static Icon tileIcon(char tile, int size, int column, int row) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(java.awt.Component component, java.awt.Graphics graphics, int x, int y) {
                var g = (java.awt.Graphics2D) graphics.create();
                try {
                    g.translate(x, y); g.clipRect(0, 0, size, size); g.scale(size / 56.0, size / 56.0);
                    g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    SwingRenderer.tile(g, '.', 56, column, row, 0, false);
                    if (tile != '.') SwingRenderer.tile(g, tile, 56, column, row, 0, false);
                } finally { g.dispose(); }
            }
        };
    }
    Path chooseSave() {
        JFileChooser chooser = new JFileChooser(); chooser.setSelectedFile(new java.io.File("custom-garden.map"));
        return chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile().toPath() : null;
    }
    Path chooseLoad() {
        JFileChooser chooser = new JFileChooser();
        return chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile().toPath() : null;
    }
    boolean confirmReplace() {
        return JOptionPane.showConfirmDialog(this, "Ganti file map yang sudah ada?",
                "Konfirmasi simpan", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
    boolean confirmDiscard() {
        return JOptionPane.showConfirmDialog(this, "Lanjut tanpa menyimpan perubahan map?",
                "Perubahan map", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
    void showStatus(String message) { status.setText(message); }
    void showError(Exception e) { status.setText("Map belum valid. Periksa pesan kesalahan."); JOptionPane.showMessageDialog(this, e.getMessage(), "Map Maker", JOptionPane.ERROR_MESSAGE); }
    private static void addButton(JPanel parent, String label, Runnable action) {
        JButton button = new JButton(label); GameTheme.button(button); button.addActionListener(event -> action.run()); parent.add(button);
    }
}
