package nangor.tools;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import nangor.core.BombType;
import nangor.core.Direction;
import nangor.ui.swing.Sprites;
import nangor.ui.swing.Theme;

/** B03 - Map Maker bergaya sama dengan game: pilih alat, lukis/seret, validasi langsung, simpan dan muat. */
public final class MapMakerFrame extends JFrame {
    static final int CELL = 48;
    private static final String[] NAMES = {"Tembok", "Blok", "Blok Baja", "Lantai", "Player", "Musuh", "Boss", "Pintu"};

    private final MapEditorModel model = new MapEditorModel();
    private final Path customPath;
    private final JLabel status = new JLabel(" ");
    private final JLabel[] counters = new JLabel[4];
    private final Canvas canvas = new Canvas();
    private char brush = '#';

    public MapMakerFrame(Path customPath) {
        super("Nangor Blast - Map Maker");
        this.customPath = customPath;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout(14, 14));
        ((JComponent) getContentPane()).setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        add(canvas, BorderLayout.CENTER);
        add(sidebar(), BorderLayout.EAST);
        status.setFont(Theme.sans(Font.BOLD, 13));
        status.setForeground(Theme.MUTED);
        add(status, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(null);
        refresh(true);
    }

    private JPanel sidebar() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.add(title("ALAT"));
        ButtonGroup group = new ButtonGroup();
        JPanel tools = new JPanel(new java.awt.GridLayout(0, 2, 6, 6));
        tools.setOpaque(false);
        for (int i = 0; i < MapEditorModel.PALETTE.length(); i++) {
            char c = MapEditorModel.PALETTE.charAt(i);
            JToggleButton b = new JToggleButton(NAMES[i], new ImageIcon(preview(c, 34))) {
                @Override protected void paintComponent(Graphics g) {
                    g.setColor(isSelected() ? Theme.GOLD_DARK : Theme.PANEL_LIGHT);
                    g.fillRect(0, 0, getWidth(), getHeight());
                    super.paintComponent(g);
                }
            };
            style(b);
            b.setContentAreaFilled(false);
            b.setToolTipText(MapMakerApp.describe(c) + "  (tombol " + (i + 1) + ")");
            b.setSelected(c == brush);
            b.addActionListener(e -> brush = c);
            group.add(b);
            tools.add(b);
            int key = KeyEvent.VK_1 + i;
            getRootPane().registerKeyboardAction(e -> { b.setSelected(true); brush = c; }, KeyStroke.getKeyStroke(key, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        }
        p.add(tools);
        p.add(Box.createVerticalStrut(14));
        p.add(title("JUMLAH"));
        String[] labels = {"Player", "Musuh", "Boss", "Pintu"};
        for (int i = 0; i < counters.length; i++) {
            counters[i] = new JLabel(labels[i]);
            counters[i].setFont(Theme.mono(Font.BOLD, 14));
            counters[i].setForeground(Theme.TEXT);
            p.add(counters[i]);
        }
        p.add(Box.createVerticalStrut(14));
        p.add(title("AKSI"));
        p.add(action("Map Baru (template)", () -> { model.reset(); refresh(true); }));
        p.add(action("Kosongkan", () -> { model.clear(); refresh(true); }));
        p.add(action("Muat...", this::load));
        p.add(action("Validasi", () -> refresh(true)));
        p.add(action("Simpan sebagai Custom Map", this::saveCustom));
        p.add(action("Simpan Sebagai...", this::saveAs));
        p.add(Box.createVerticalGlue());
        JLabel tip = new JLabel("<html><body style='width:200px'>Klik / seret untuk melukai. Klik kanan = lantai. Tombol 1-8 memilih alat.</body></html>");
        tip.setFont(Theme.sans(Font.PLAIN, 12));
        tip.setForeground(Theme.MUTED);
        p.add(Box.createVerticalStrut(10));
        p.add(tip);
        return p;
    }

    private static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.sans(Font.BOLD, 13));
        l.setForeground(Theme.GOLD);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private JButton action(String text, Runnable r) {
        JButton b = new JButton(text);
        style(b);
        b.setAlignmentX(LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        b.addActionListener(e -> r.run());
        return b;
    }

    private static void style(javax.swing.AbstractButton b) {
        b.setBackground(Theme.PANEL_LIGHT);
        b.setForeground(Theme.TEXT);
        b.setFocusPainted(false);
        b.setFont(Theme.sans(Font.BOLD, 12));
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(255, 255, 255, 40)), BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        b.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    }

    private static BufferedImage preview(char c, int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintCell(g, size, c, 0, 1, 0);
        g.dispose();
        return img;
    }

    /** Menggambar satu sel (tanah + isinya) dengan sprite yang sama dengan game. */
    static void paintCell(Graphics2D g, double s, char c, int tx, int ty, double t) {
        Sprites.floor(g, s, tx, ty);
        switch (c) {
            case '#' -> Sprites.wall(g, s, tx, ty);
            case 'D' -> Sprites.crate(g, s);
            case 'R' -> Sprites.reinforced(g, s, t);
            case 'P' -> Sprites.player(g, s, 0, Direction.DOWN, t, false);
            case 'E' -> Sprites.slime(g, s, false, false, t, tx + ty);
            case 'B' -> Sprites.dragon(g, s, Direction.DOWN, false, 1, false, t);
            case 'X' -> Sprites.exit(g, s, t, true);
            default -> { }
        }
    }

    // ---------------------------------------------------------------- aksi

    /** Memperbarui penghitung dan (opsional) status validasi. */
    private void refresh(boolean validate) {
        int[] need = {1, 5, 1, 1};
        char[] sym = {'P', 'E', 'B', 'X'};
        String[] labels = {"Player", "Musuh ", "Boss  ", "Pintu "};
        for (int i = 0; i < counters.length; i++) {
            int n = model.count(sym[i]);
            counters[i].setText(String.format("%s %d / %d %s", labels[i], n, need[i], n == need[i] ? "✓" : "✗"));
            counters[i].setForeground(n == need[i] ? Theme.GREEN : Theme.RED);
        }
        if (validate) {
            Optional<String> problem = model.validate();
            status.setForeground(problem.isPresent() ? Theme.RED : Theme.GREEN);
            status.setText(problem.map(p -> "<html>Tidak valid: " + p.replace("; ", "<br>") + "</html>").orElse("Map valid - siap disimpan dan dimainkan."));
            pack();
        }
        canvas.repaint();
    }

    private void saveCustom() { saveTo(customPath); }

    private void saveAs() {
        JFileChooser fc = new JFileChooser(customPath.toAbsolutePath().getParent() == null ? null : customPath.toAbsolutePath().getParent().toFile());
        fc.setSelectedFile(customPath.toAbsolutePath().toFile());
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) saveTo(fc.getSelectedFile().toPath());
    }

    private void saveTo(Path file) {
        try {
            Optional<String> problem = model.save(file);
            if (problem.isPresent()) {
                JOptionPane.showMessageDialog(this, problem.get(), "Map tidak valid", JOptionPane.ERROR_MESSAGE);
                refresh(true);
            } else {
                status.setForeground(Theme.GREEN);
                status.setText("Tersimpan di " + file + "  -  pilih 'Custom Map' di menu utama untuk memainkannya.");
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Gagal menyimpan: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void load() {
        JFileChooser fc = new JFileChooser(customPath.toAbsolutePath().getParent() == null ? null : customPath.toAbsolutePath().getParent().toFile());
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            model.load(fc.getSelectedFile().toPath());
            refresh(true);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Gagal memuat: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    MapEditorModel model() { return model; }

    // ---------------------------------------------------------------- kanvas

    private final class Canvas extends JComponent {
        private int hx = -1, hy = -1;
        private final long start = System.nanoTime();
        private final javax.swing.Timer anim = new javax.swing.Timer(40, e -> repaint());

        Canvas() {
            setPreferredSize(new Dimension(MapEditorModel.W * CELL, MapEditorModel.H * CELL));
            MouseAdapter m = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { apply(e); }
                @Override public void mouseDragged(MouseEvent e) { apply(e); }
                @Override public void mouseMoved(MouseEvent e) { hx = e.getX() / CELL; hy = e.getY() / CELL; }
                @Override public void mouseExited(MouseEvent e) { hx = hy = -1; }
                @Override public void mouseReleased(MouseEvent e) { refresh(true); }
            };
            addMouseListener(m);
            addMouseMotionListener(m);
            anim.start();
        }

        private void apply(MouseEvent e) {
            hx = e.getX() / CELL;
            hy = e.getY() / CELL;
            if (e.getX() < 0 || e.getY() < 0) return;
            model.paint(hx, hy, javax.swing.SwingUtilities.isRightMouseButton(e) ? '.' : brush);
            refresh(false);
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double t = (System.nanoTime() - start) / 1e9;
            for (int y = 0; y < MapEditorModel.H; y++) {
                for (int x = 0; x < MapEditorModel.W; x++) {
                    Graphics2D c = (Graphics2D) g.create();
                    c.translate(x * CELL, y * CELL);
                    paintCell(c, CELL, model.get(x, y), x, y, t);
                    c.dispose();
                }
            }
            if (hx >= 0 && hy >= 0 && hx < MapEditorModel.W && hy < MapEditorModel.H) {
                g.setColor(new Color(255, 255, 255, 40));
                g.fillRect(hx * CELL, hy * CELL, CELL, CELL);
                g.setColor(Theme.GOLD);
                g.setStroke(new BasicStroke(2f));
                g.drawRect(hx * CELL + 1, hy * CELL + 1, CELL - 2, CELL - 2);
            }
            g.dispose();
        }
    }

    static {
        // memastikan kelas yang dipakai sprite termuat saat editor dibuka tanpa game
        BombType.valueOf("NORMAL");
    }
}
