package nangor.gui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import nangor.audio.SoundPlayer;
import nangor.core.GameCommand;
import nangor.core.GameSnapshot;
import nangor.core.GameState;
import nangor.core.map.MapDefinition;

@SuppressWarnings("serial")
public final class GameWindow extends JFrame {
    private final GameController controller;
    private final CardLayout cards = new CardLayout();
    private final JPanel screens = new JPanel(cards);
    private final MenuTransition transition;
    private final IntroScreen intro;
    private final JPanel game = new JPanel(new BorderLayout(8, 8));
    private final SwingRenderer arena = new SwingRenderer();
    private final JCheckBox coop = new JCheckBox("Dua pemain (co-op)");
    private final JCheckBox pvp = new JCheckBox("PvP 2 pemain");
    private final JLabel soundLabel = new JLabel();
    private final JLabel mapLabel = new JLabel("Map: Green Garden asli");
    private final GameplayHud hud;
    private JPanel pauseOverlay;
    private final JLabel pauseTitle = new JLabel("Permainan dijeda", JLabel.CENTER);
    private final JButton resume;
    private final JButton restart;
    /** Legenda tile kampanye (block, enemy, Draco, exit); disembunyikan di PvP. */
    private final JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JLabel player2Hint = new JLabel("P2: Panah / Enter bomb / J,K,L jenis / / remote / Ctrl perisai");

    private final JLabel bestLabel = new JLabel("Skor terbaik: -");
    private final JLabel endScores = new JLabel(" ", JLabel.CENTER);

    public GameWindow(MapDefinition map, long seed, java.nio.file.Path scoreFile, SoundPlayer sound) {
        super("Nangor Blast: Green Garden");
        if (!SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("GUI harus dibuat pada EDT");
        controller = new GameController(this, map, seed, new nangor.runtime.HighScoreRecorder(scoreFile), sound);
        showSound(sound.enabled());
        resume = GameTheme.woodenButton("Lanjut", () -> controller.command(GameCommand.Action.PAUSE));
        restart = GameTheme.woodenButton("Ulangi", controller::restart);
        hud = new GameplayHud(controller::cycleBomb, () -> controller.command(GameCommand.Action.PAUSE));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        transition = new MenuTransition(() -> cards.show(screens, "menu")); setGlassPane(transition);
        intro = new IntroScreen(controller::openMenu, this::dispose);
        screens.add(intro, "intro"); screens.add(menu(), "menu"); screens.add(game(), "game"); setContentPane(screens);
        controller.bindKeys(game); controller.startLoop();
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent event) { controller.close(); }
        });
        addWindowFocusListener(new WindowAdapter() {
            @Override public void windowLostFocus(WindowEvent event) {
                controller.focusLost();
            }
        });
        setMinimumSize(new Dimension(820, 760)); setSize(1100, 820); setLocationByPlatform(true);
    }

    public void setModes(boolean cooperative, boolean versus) {
        coop.setSelected(cooperative); pvp.setSelected(versus);
    }

    /** Memakai map selain bawaan (opsi --map atau --random); tombol Reset tetap kembali ke bawaan. */
    public void useMap(String name, MapDefinition map) { controller.useMap(name, map); }

    void showSound(boolean on) { soundLabel.setText("Suara (M): " + (on ? "aktif" : "mati")); }

    private JPanel menu() {
        JPanel outer = new JPanel(new java.awt.GridBagLayout()) {
            @Override protected void paintComponent(java.awt.Graphics graphics) {
                super.paintComponent(graphics);
                var background = GameAssets.image("menu-background");
                double scale = Math.max(getWidth() / (double) background.getWidth(), getHeight() / (double) background.getHeight());
                int width = (int) Math.ceil(background.getWidth() * scale), height = (int) Math.ceil(background.getHeight() * scale);
                graphics.drawImage(background, getWidth() - width, (getHeight() - height) / 2, width, height, null);
            }
        };
        JPanel content = new JPanel(new java.awt.GridBagLayout()); content.setOpaque(false);
        java.awt.GridBagConstraints row = new java.awt.GridBagConstraints(); row.gridx = 0; row.gridy = 0;
        row.insets = new java.awt.Insets(0, 0, 8, 0);
        JLabel title = new JLabel(GameAssets.icon("logo", 360, 144)); title.getAccessibleContext().setAccessibleName("Nangor Blast");
        content.add(title, row);
        java.util.List<JButton> actions = java.util.List.of(
                GameTheme.woodenButton("Mulai permainan", controller::startGame),
                GameTheme.woodenButton("Map Maker", controller::editMap),
                GameTheme.woodenButton("Cara bermain", controller::help),
                GameTheme.woodenButton("Kembali", controller::returnToIntro),
                GameTheme.woodenButton("Keluar", this::dispose));
        for (JButton action : actions) {
            row.gridy++; row.insets = new java.awt.Insets(0, 0, 2, 0);
            action.setPreferredSize(new Dimension(360, 58)); action.setFont(GameAssets.font(22f)); content.add(action, row);
        }
        JPanel settings = new JPanel() {
            @Override protected void paintComponent(java.awt.Graphics graphics) {
                super.paintComponent(graphics);
                GameAssets.draw((java.awt.Graphics2D) graphics, "menu-settings-panel", 0, 0, getWidth(), getHeight());
            }
        };
        settings.setOpaque(false); settings.setLayout(new BoxLayout(settings, BoxLayout.Y_AXIS));
        settings.setPreferredSize(new Dimension(360, 240)); settings.setBorder(BorderFactory.createEmptyBorder(28, 28, 24, 28));
        JLabel heading = new JLabel("Pengaturan"); heading.setFont(GameAssets.font(24f)); settings.add(heading);
        settings.add(Box.createVerticalStrut(6));
        JPanel mapRow = new JPanel(new BorderLayout(4, 0)); mapRow.setOpaque(false);
        mapLabel.setFont(GameAssets.font(18f)); mapLabel.setForeground(GameTheme.PAPER); mapRow.add(mapLabel, BorderLayout.CENTER);
        JButton reset = GameTheme.woodenButton("Reset", controller::resetMap);
        reset.setToolTipText("Kembali ke map Green Garden bawaan"); reset.setFont(GameAssets.font(16f));
        reset.setPreferredSize(new Dimension(76, 32)); mapRow.add(reset, BorderLayout.EAST);
        mapRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36)); settings.add(mapRow); settings.add(Box.createVerticalStrut(6));
        for (JCheckBox option : new JCheckBox[]{coop, pvp}) {
            option.setFont(GameAssets.font(20f)); option.setForeground(GameTheme.PAPER); option.setOpaque(false);
            option.setIcon(GameAssets.icon("checkbox-off", 28, 28)); option.setSelectedIcon(GameAssets.icon("checkbox-on", 28, 28));
            option.setRolloverIcon(option.getIcon()); option.setRolloverSelectedIcon(option.getSelectedIcon());
            option.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));            option.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            settings.add(option);
        }
        // Co-op dan PvP saling eksklusif: mencentang satu melepas yang lain.
        coop.addItemListener(e -> { if (coop.isSelected()) pvp.setSelected(false); });
        pvp.addItemListener(e -> { if (pvp.isSelected()) coop.setSelected(false); });
        bestLabel.setFont(GameAssets.font(16f)); settings.add(bestLabel);
        for (java.awt.Component component : settings.getComponents()) {
            component.setForeground(GameTheme.PAPER);
            if (component instanceof javax.swing.JComponent child) child.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT);
        }
        row.gridy++; row.insets = new java.awt.Insets(6, 0, 0, 0); content.add(settings, row);
        java.awt.GridBagConstraints constraints = new java.awt.GridBagConstraints();
        constraints.weightx = 1; constraints.weighty = 1; constraints.anchor = java.awt.GridBagConstraints.WEST;
        constraints.insets = new java.awt.Insets(8, 40, 8, 24); outer.add(content, constraints); return outer;
    }

    private JPanel game() {
        game.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        game.setBackground(Theme.BG);
        JPanel hudSlot = new JPanel(new BorderLayout()); hudSlot.setOpaque(false);
        hudSlot.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0)); hudSlot.add(hud, BorderLayout.CENTER);
        game.add(hudSlot, BorderLayout.NORTH);
        JPanel stack = new JPanel() {
            // Arena repaints must include the overlapping pause panel.
            @Override public boolean isOptimizedDrawingEnabled() { return false; }
        };
        stack.setLayout(new javax.swing.OverlayLayout(stack));
        pauseOverlay = new JPanel(new java.awt.GridBagLayout()) {
            @Override protected void paintComponent(java.awt.Graphics graphics) {
                graphics.setColor(new java.awt.Color(0, 0, 0, 155)); graphics.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        pauseOverlay.setOpaque(false);
        pauseOverlay.addMouseListener(new java.awt.event.MouseAdapter() { });
        JPanel panel = new JPanel(new java.awt.GridLayout(6, 1, 0, 8)) {
            @Override protected void paintComponent(java.awt.Graphics graphics) {
                var g = (java.awt.Graphics2D) graphics.create();
                try {
                    g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                    g.drawImage(GameAssets.image("menu-settings-panel"), 0, 0, getWidth(), getHeight(), null);
                } finally { g.dispose(); }
            }
        };
        panel.setOpaque(false); panel.setBorder(BorderFactory.createEmptyBorder(30, 40, 32, 40));
        panel.setPreferredSize(new Dimension(420, 470));
        pauseTitle.setFont(GameAssets.font(26f)); pauseTitle.setForeground(Theme.TEXT); panel.add(pauseTitle);
        pauseTitle.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        endScores.setFont(GameAssets.font(18f)); endScores.setForeground(Theme.TEXT); panel.add(endScores);
        panel.add(resume); panel.add(restart);
        panel.add(GameTheme.woodenButton("Cara Bermain", controller::help));
        panel.add(GameTheme.woodenButton("Menu Awal", controller::backToMenu));
        for (java.awt.Component child : panel.getComponents()) if (child instanceof JButton action) {
            action.setFont(GameAssets.font(24f));
        }
        pauseOverlay.add(panel); pauseOverlay.setVisible(false);
        stack.add(pauseOverlay); stack.add(arena); game.add(stack, BorderLayout.CENTER);
        JPanel info = new JPanel(); info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBackground(Theme.PANEL); info.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        JPanel statusRow = new JPanel(new BorderLayout()); statusRow.setOpaque(false);
        statusRow.add(hud.statusLabel(), BorderLayout.CENTER);
        statusRow.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT); info.add(statusRow);
        JLabel player1Hint = new JLabel("P1: WASD / Spasi bomb / 1,2,3 jenis / Q remote / Shift perisai");
        for (JLabel label : new JLabel[]{player1Hint, player2Hint, soundLabel}) {
            label.setFont(GameAssets.font(17f)); label.setForeground(Theme.TEXT);
            label.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT); info.add(label);
        }
        legend.setOpaque(false);
        char[] art = {'#', 'D', 'R', 'E', 'B', 'X', '!'};
        String[] names = {"Batu", "Peti", "Reinforced", "Enemy", "Draco", "Exit", "Bahaya"};
        for (int i = 0; i < art.length; i++) {
            JLabel label = new JLabel(names[i], SwingRenderer.icon(art[i], 24), JLabel.LEFT);
            label.setFont(GameAssets.font(17f)); label.setForeground(Theme.TEXT); legend.add(label);
        }
        legend.setAlignmentX(java.awt.Component.LEFT_ALIGNMENT); info.add(legend);
        game.add(info, BorderLayout.SOUTH); return game;
    }

    boolean cooperative() { return coop.isSelected(); }
    boolean pvp() { return pvp.isSelected(); }
    void fadeToMenu(long now) { transition.begin(now); }
    void showMenu() { cards.show(screens, "menu"); }
    void showIntro() { intro.reset(); cards.show(screens, "intro"); }
    void setMapName(String name) { mapLabel.setText(name); }

    void editMap(MapDefinition map, java.util.function.Consumer<MapDefinition> apply) {
        new MapEditor(this, map, apply).setVisible(true);
    }

    void showError(String title, String message) { JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE); }

    void showGame(GameSnapshot snapshot) {
        arena.resetAnimation();
        cards.show(screens, "game"); render(snapshot); arena.requestFocusInWindow();
    }

    boolean advanceAnimations(long now) {
        if (game.isShowing()) arena.advance(now);
        if (transition.running()) { transition.advance(now); return true; }
        if (intro.isShowing()) { intro.advance(now); return true; }
        return false;
    }

    void render(GameSnapshot snapshot) {
        arena.render(snapshot);
        hud.render(snapshot);
        boolean coOp = snapshot.players().size() > 1;
        if (player2Hint.isVisible() != coOp) { player2Hint.setVisible(coOp); game.revalidate(); }
        if (legend.isVisible() == snapshot.pvp()) { legend.setVisible(!snapshot.pvp()); game.revalidate(); }
        boolean show = snapshot.state() == GameState.PAUSED || snapshot.state() == GameState.WIN || snapshot.state() == GameState.LOSE;
        boolean changed = pauseOverlay.isVisible() != show;
        pauseOverlay.setVisible(show);
        boolean versus = snapshot.pvp();
        pauseTitle.setText(versus && snapshot.state() != GameState.PAUSED ? snapshot.message()
                : snapshot.state() == GameState.WIN ? "Kebun terselamatkan!"
                : snapshot.state() == GameState.LOSE ? "Permainan berakhir" : "Permainan dijeda");
        boolean ended = snapshot.state() == GameState.WIN || snapshot.state() == GameState.LOSE;
        endScores.setText(versus ? pvpLives(snapshot)
                : (ended ? "Skor akhir " : "Skor ") + snapshot.score() + " / Terbaik " + best(controller.highScores(), 1));
        resume.setEnabled(snapshot.state() == GameState.PAUSED);
        restart.setEnabled(snapshot.state() == GameState.PAUSED || snapshot.state() == GameState.WIN || snapshot.state() == GameState.LOSE);
        if (changed) {
            game.revalidate(); game.validate(); game.repaint();
            if (show) (resume.isEnabled() ? resume : restart).requestFocusInWindow(); else arena.requestFocusInWindow();
        }
    }
    void showHighScores(java.util.List<Integer> top) {
        String text = "Skor terbaik: " + best(top, 3);
        if (!text.equals(bestLabel.getText())) bestLabel.setText(text);
    }

    /** PvP tidak memakai skor; layar jeda/akhir menampilkan sisa nyawa kedua pemain. */
    private static String pvpLives(GameSnapshot snapshot) {
        var players = snapshot.players();
        return "Nyawa P1 " + players.get(0).lives() + " / P2 " + players.get(1).lives();
    }

    private static String best(java.util.List<Integer> top, int count) {
        return top.isEmpty() ? "-" : top.stream().limit(count).map(String::valueOf)
                .collect(java.util.stream.Collectors.joining(", "));
    }

    void resetGameplayAnimation() { arena.resetAnimation(); }
    void showHelp() {
        JTextArea text = new JTextArea("Tujuan: kalahkan 5 enemy dan Draco, lalu masuk X sebelum 300 detik.\n"
                + "Draco rentan 4 detik setelah Fire Breath atau Swoop. Hindari ! dan ^.\n\n"
                + "P1: WASD gerak; Spasi bomb; 1/2/3 (E Pumped) jenis; Q remote; Shift perisai.\n"
                + "P2: Panah gerak; Enter bomb; J/K/L jenis; / remote; Ctrl perisai.\n"
                + "P atau Escape: jeda/lanjut. M: suara aktif/mati. Kehilangan fokus menjeda.\n\n"
                + "Normal: fuse 3 s. Pumped: 4,5 s, jangkauan +2, menghancurkan R.\n"
                + "Remote: ambil r, pilih jenis Remote, lalu detonasi milik sendiri.\n"
                + "Bomb Kick (selalu aktif): bergerak ke arah bomb; bomb meluncur sampai terhalang.\n"
                + "Perisai: kebal 2 s, cooldown 12 s. Pause membekukan cooldown.\n\n"
                + "+ kapasitas | f jangkauan | s kecepatan | r remote | h nyawa\n"
                + "Co-op: power-up dibagi ke kedua pemain; skor/timer bersama; ledakan dapat\n"
                + "melukai kedua pemain; pemain boleh menempati tile yang sama. LOSE jika\n"
                + "keduanya habis nyawa atau waktu habis.\n"
                + "PvP: arena tanpa enemy, pemain saling menghalangi, yang terakhir hidup menang.\n\n"
                + "Map Maker: pilih tile lalu klik atau Tab/Spasi. Map acak mengisi arena\n"
                + "sesuai kesulitan. Urungkan membatalkan\n"
                + "edit. Simpan/Muat memakai satu file .map. Pakai map untuk bermain.\n"
                + "Validasi memeriksa rute dan keterjangkauan; coba bermain untuk\n"
                + "memastikan map buatan dapat diselesaikan sebelum batas waktu.");
        text.setEditable(false); text.setCaretPosition(0); text.setRows(22); text.setColumns(68);
        text.setFont(GameAssets.font(16f));
        JPanel help = new JPanel(new BorderLayout()); help.add(new JScrollPane(text), BorderLayout.CENTER);
        JPanel items = new JPanel(new FlowLayout(FlowLayout.LEFT));
        char[] art = {'#', 'D', 'R', 'E', 'B', 'X', '!', '+', 'f', 's', 'r', 'h'};
        String[] names = {"Batu", "Peti", "Reinforced", "Enemy", "Draco", "Exit", "Bahaya", "Kapasitas", "Api", "Speed", "Remote", "Nyawa"};
        items.setLayout(new java.awt.GridLayout(3, 4, 8, 4));
        for (int i = 0; i < art.length; i++) {
            JLabel label = new JLabel(names[i], SwingRenderer.icon(art[i], 24), JLabel.LEFT);
            label.setFont(GameAssets.font(16f)); items.add(label);
        }
        help.add(items, BorderLayout.SOUTH);
        JOptionPane.showMessageDialog(this, help, "Cara bermain", JOptionPane.INFORMATION_MESSAGE);
        if (game.isShowing()) {
            if (pauseOverlay.isVisible()) resume.requestFocusInWindow(); else arena.requestFocusInWindow();
        }
    }
}
