package nangor.gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.Locale;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import nangor.core.bomb.BombType;
import nangor.core.GameSnapshot;
import nangor.core.GameState;
import nangor.core.map.PowerUpType;

/**
 * Satu papan HUD: kartu pemain dengan ikon di kiri/kanan, waktu + skor + Draco di tengah, Menu di ujung.
 * Pada PvP bagian tengah menampilkan waktu dan mode saja, karena tidak ada skor maupun Draco.
 */
@SuppressWarnings("serial")
final class GameplayHud extends JPanel {
    private static final int CARD_W = 292, CARD_H = 112, CENTER_W = 264, CENTER_MIN = 210;
    private static final double MIN_SCALE = 0.68;
    private static final Color CHIP = Theme.alpha(Color.BLACK, 70);
    private static final Color DRACO = new Color(0xB07CE0);

    private GameSnapshot snapshot;
    private final PlayerCard[] players = new PlayerCard[2];
    private final JButton[][] arrows = new JButton[2][2];
    private final JLabel status = new JLabel(" ", JLabel.LEFT);
    private final Icon[] portraits = {SwingRenderer.icon('P', 36), SwingRenderer.icon('2', 36)};
    private final Icon[] bombIcons = new Icon[BombType.values().length];
    private final Icon fire = SwingRenderer.icon(PowerUpType.FIRE_UP.symbol, 24);
    private final Icon speed = SwingRenderer.icon(PowerUpType.SPEED_UP.symbol, 24);
    private final Icon remote = SwingRenderer.icon(PowerUpType.REMOTE.symbol, 24);
    private final JPanel center = new JPanel() {
        @Override protected void paintComponent(Graphics graphics) { paintCenter((Graphics2D) graphics); }
    };

    GameplayHud(BiConsumer<Integer, Integer> selectBomb, Runnable openMenu) {
        super(new BorderLayout(10, 0)); setPreferredSize(new Dimension(784, 132)); setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        getAccessibleContext().setAccessibleName("Status permainan");
        for (BombType type : BombType.values()) bombIcons[type.ordinal()] = SwingRenderer.icon(type.symbol, 30);

        JPanel row = new JPanel(new GridBagLayout()); row.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints(); c.gridy = 0; c.weighty = 1; c.fill = GridBagConstraints.VERTICAL;
        c.insets = new Insets(0, 8, 0, 8);
        for (int i = 0; i < 2; i++) {
            final int index = i;
            PlayerCard card = new PlayerCard(index);
            for (int j = 0; j < 2; j++) {
                int delta = j == 0 ? -1 : 1;
                JButton arrow = control(j == 0 ? "<" : ">", () -> selectBomb.accept(index, delta));
                arrow.getAccessibleContext().setAccessibleName("P" + (index + 1) + (j == 0 ? " bomb sebelumnya" : " bomb berikutnya"));
                arrow.setFont(GameAssets.font(16f)); arrow.setMargin(new Insets(0, 0, 0, 0));
                arrow.setBorder(BorderFactory.createLineBorder(Theme.GOLD_DARK, 1));
                arrows[i][j] = arrow; card.add(arrow);
            }
            players[i] = card;
            c.gridx = i == 0 ? 0 : 2; c.weightx = 1; c.anchor = i == 0 ? GridBagConstraints.WEST : GridBagConstraints.EAST;
            row.add(card, c);
        }
        center.setOpaque(false);
        center.setPreferredSize(new Dimension(CENTER_W, CARD_H)); center.setMinimumSize(new Dimension(CENTER_MIN, CARD_H));
        c.gridx = 1; c.weightx = 0; c.anchor = GridBagConstraints.CENTER; row.add(center, c);

        JButton menu = control("Menu", openMenu); menu.setToolTipText("Menu permainan (P / Escape)");
        menu.getAccessibleContext().setAccessibleName("Menu permainan");
        menu.setPreferredSize(new Dimension(88, 44));
        menu.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.GOLD_DARK, 1),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        JPanel menuSlot = new JPanel(new GridBagLayout()); menuSlot.setOpaque(false); menuSlot.add(menu);
        add(row, BorderLayout.CENTER); add(menuSlot, BorderLayout.EAST);
        status.setFont(GameAssets.font(19f)); status.setForeground(Theme.GOLD);
    }

    JLabel statusLabel() { return status; }

    static JButton control(String text, Runnable action) {
        JButton button = new JButton(text); GameTheme.button(button); button.setFont(GameAssets.font(18f));
        button.addActionListener(event -> action.run()); return button;
    }

    void render(GameSnapshot next) {
        GameSnapshot previous = snapshot;
        boolean changed = previous == null || previous.state() != next.state();
        boolean layoutChanged = previous == null || previous.players().size() != next.players().size();
        snapshot = next;
        if (previous == null || previous.secondsLeft() != next.secondsLeft() || previous.score() != next.score()
                || dracoHp(previous) != dracoHp(next) || previous.bossPhase() != next.bossPhase() || previous.vulnerable() != next.vulnerable()) {
            center.repaint(); changed = true;
        }
        for (int i = 0; i < 2; i++) {
            boolean present = i < next.players().size();
            if (layoutChanged) { for (JButton arrow : arrows[i]) arrow.setVisible(present); players[i].repaint();
                // Solo: ruang Player 2 dipersempit selebar tombol Menu supaya panel tengah tetap di tengah layar.
                if (i == 1) { int w = present ? CARD_W : CARD_W - 98; players[1].setPreferredSize(new Dimension(w, CARD_H)); players[1].setMinimumSize(scaled(w)); } }
            if (!present) continue;
            var p = next.players().get(i);
            var old = previous != null && i < previous.players().size() ? previous.players().get(i) : null;
            boolean enabled = next.state() == GameState.PLAYING && p.lives() > 0;
            for (JButton arrow : arrows[i]) if (arrow.isEnabled() != enabled) arrow.setEnabled(enabled);
            if (!sameDisplay(old, p)) { players[i].repaint(); changed = true; }
        }
        if (previous == null || !next.message().equals(previous.message())) {
            status.setText(next.message()); changed = true;
        }
        status.setToolTipText(next.pvp() ? "Mode PvP: pemain terakhir yang hidup menang"
                : "Skor " + next.score() + " / Draco " + dracoHp(next) + "/8 / Fase " + next.bossPhase());
        if (changed || layoutChanged) {
            StringBuilder description = new StringBuilder(next.state() + (next.pvp() ? ", PvP" : ", skor " + next.score())
                    + ", waktu " + next.secondsLeft());
            for (int i = 0; i < next.players().size(); i++) {
                var p = next.players().get(i);
                description.append("; P").append(i + 1).append(": nyawa ").append(p.lives()).append(", bomb ")
                        .append(p.selected()).append(", remote ").append(p.remote()).append(", perisai ")
                        .append((p.shieldCooldownMillis() + 999) / 1000).append(" s");
            }
            getAccessibleContext().setAccessibleDescription(description.toString());
        }
        if (layoutChanged) revalidate();
    }

    private static Dimension scaled(int width) { return new Dimension((int) (width * MIN_SCALE), (int) (CARD_H * MIN_SCALE)); }

    private static int dracoHp(GameSnapshot s) {
        return s.enemies().stream().filter(e -> e.kind().equals("DRACO")).mapToInt(GameSnapshot.EnemyView::health).sum();
    }

    private static boolean sameDisplay(GameSnapshot.PlayerView a, GameSnapshot.PlayerView b) {
        return a != null && a.lives() == b.lives() && a.capacity() == b.capacity() && a.occupiedSlots() == b.occupiedSlots()
                && a.range() == b.range() && a.speed() == b.speed() && a.selected() == b.selected() && a.remote() == b.remote()
                && (a.shieldCooldownMillis() + 999) / 1000 == (b.shieldCooldownMillis() + 999) / 1000;
    }

    // ---------- papan kayu ----------
    @Override protected void paintComponent(Graphics graphics) {
        var g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Theme.PANEL); g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g.setColor(Theme.GOLD_DARK); g.setStroke(new BasicStroke(2f)); g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
        } finally { g.dispose(); }
    }

    // ---------- tengah: waktu, skor, Draco ----------
    private void paintCenter(Graphics2D graphics) {
        if (snapshot == null) return;
        var g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = center.getWidth(), half = w / 2;
            g.setColor(CHIP); g.fillRoundRect(0, 0, w, 66, 10, 10);
            g.setColor(Theme.alpha(Theme.GOLD_DARK, 160)); g.drawLine(half, 10, half, 56);
            String time = String.format(Locale.ROOT, "%02d:%02d", snapshot.secondsLeft() / 60, snapshot.secondsLeft() % 60);
            readout(g, "WAKTU", time, snapshot.secondsLeft() <= 30 ? Theme.RED : Theme.TEXT, 0, half);
            if (snapshot.pvp()) {
                readout(g, "MODE", "PvP", Theme.GOLD, half, w - half);
                g.setFont(GameAssets.font(15f)); g.setColor(Theme.TEXT);
                String goal = "Terakhir hidup menang";
                g.drawString(goal, (w - g.getFontMetrics().stringWidth(goal)) / 2, 86);
                return;
            }
            readout(g, "SKOR", Integer.toString(snapshot.score()), Theme.GOLD, half, w - half);

            int hp = dracoHp(snapshot), segments = 8, gap = 3, y = 74;
            g.setFont(GameAssets.font(15f)); g.setColor(Theme.TEXT);
            g.drawString("Draco", 2, y + 12);
            String phase = snapshot.vulnerable() ? "RENTAN" : "Fase " + snapshot.bossPhase();
            g.setColor(snapshot.vulnerable() ? Theme.GOLD : Theme.TEXT);
            g.drawString(phase, w - 2 - g.getFontMetrics().stringWidth(phase), y + 12);
            int barY = y + 20, barW = w - 4, segW = (barW - gap * (segments - 1)) / segments;
            for (int i = 0; i < segments; i++) {
                g.setColor(i < hp ? (snapshot.vulnerable() ? Theme.GOLD : DRACO) : Theme.alpha(Theme.PANEL_LIGHT, 200));
                g.fillRoundRect(2 + i * (segW + gap), barY, segW, 12, 4, 4);
            }
        } finally { g.dispose(); }
    }

    private static void readout(Graphics2D g, String label, String value, Color color, int x, int width) {
        g.setFont(GameAssets.font(13f)); g.setColor(Theme.GOLD);
        FontMetrics fm = g.getFontMetrics(); g.drawString(label, x + (width - fm.stringWidth(label)) / 2, 20);
        Font big = GameAssets.font(30f); g.setFont(big); fm = g.getFontMetrics();
        while (fm.stringWidth(value) > width - 12 && big.getSize2D() > 16) { big = big.deriveFont(big.getSize2D() - 2f); g.setFont(big); fm = g.getFontMetrics(); }
        g.setColor(color); g.drawString(value, x + (width - fm.stringWidth(value)) / 2, 54);
    }

    // ---------- kartu pemain ----------
    private final class PlayerCard extends JPanel {
        private final int index;

        PlayerCard(int index) {
            super(null); this.index = index; setOpaque(false);
            setPreferredSize(new Dimension(CARD_W, CARD_H)); setMinimumSize(scaled(CARD_W));
        }

        /** Kartu mengecil seragam kalau jendela sempit, supaya isinya tidak terpotong atau bertumpuk. */
        private double scale() { return Math.max(MIN_SCALE, Math.min(1.0, getWidth() / (double) CARD_W)); }

        @Override public void doLayout() {
            JButton prev = arrows[index][0], next = arrows[index][1]; double f = scale();
            if (prev != null) prev.setBounds((int) (130 * f), (int) (4 * f), (int) Math.ceil(28 * f), (int) Math.ceil(30 * f));
            if (next != null) next.setBounds((int) ((CARD_W - 30) * f), (int) (4 * f), (int) Math.ceil(28 * f), (int) Math.ceil(30 * f));
            for (JButton arrow : arrows[index]) if (arrow != null) arrow.setFont(GameAssets.font((float) Math.max(12, 16 * f)));
        }

        @Override protected void paintComponent(Graphics graphics) {
            if (snapshot == null || index >= snapshot.players().size()) return;
            var p = snapshot.players().get(index); var g = (Graphics2D) graphics.create();
            try {
                double f = scale(); g.scale(f, f);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                // baris 1: potret, nama, nyawa
                portraits[index].paintIcon(this, g, 0, 0);
                g.setFont(GameAssets.font(16f)); g.setColor(Theme.TEXT); g.drawString("Player " + (index + 1), 42, 13);
                for (int h = 0; h < 5; h++) Sprites.heart(g, 43 + h * 16, 22, 13, h < p.lives() ? Theme.RED : Theme.PANEL_LIGHT);

                // baris 1 kanan: pemilih bomb di antara tombol < >
                int sx = 162, sw = CARD_W - 32 - sx;
                g.setColor(CHIP); g.fillRoundRect(sx, 2, sw, 34, 8, 8);
                bombIcons[p.selected().ordinal()].paintIcon(this, g, sx + 2, 4);
                g.setFont(GameAssets.font(13f)); g.setColor(Theme.TEXT);
                String type = p.selected().name(); FontMetrics fm = g.getFontMetrics();
                g.drawString(type, sx + 34 + (sw - 36 - fm.stringWidth(type)) / 2, 17);
                String slots = p.occupiedSlots() + "/" + p.capacity();
                g.setColor(Theme.GOLD); g.drawString(slots, sx + 34 + (sw - 36 - fm.stringWidth(slots)) / 2, 31);

                // baris 2: chip status dengan ikon
                int y = 48;
                int x = chip(g, fire, Integer.toString(p.range()), Theme.TEXT, 0, y, true);
                x = chip(g, speed, String.format(Locale.ROOT, "%.1fx", p.speed()), Theme.TEXT, x + 6, y, true);
                boolean shieldReady = p.shieldCooldownMillis() == 0;
                x = chip(g, null, shieldReady ? "siap" : (p.shieldCooldownMillis() + 999) / 1000 + "s",
                        shieldReady ? Theme.BLUE : Theme.TEXT, x + 6, y, true);
                chip(g, remote, p.remote() ? "siap" : "kunci", p.remote() ? Theme.GREEN : Theme.PANEL_LIGHT.brighter(), x + 6, y, p.remote());

                // baris 3: label kecil
                g.setFont(GameAssets.font(12f)); g.setColor(Theme.alpha(Theme.TEXT, 170));
                String[] names = {"api", "speed", "perisai", "remote"}; int[] xs = chipStarts;
                for (int i = 0; i < names.length; i++) g.drawString(names[i], xs[i] + 4, y + 50);
            } finally { g.dispose(); }
        }

        private final int[] chipStarts = new int[4];
        private int chipCount;

        private int chip(Graphics2D g, Icon icon, String text, Color color, int x, int y, boolean bright) {
            if (x == 0) chipCount = 0;
            chipStarts[chipCount++ % 4] = x;
            g.setFont(GameAssets.font(15f)); int tw = g.getFontMetrics().stringWidth(text), w = 30 + tw + 8;
            g.setColor(CHIP); g.fillRoundRect(x, y, w, 34, 8, 8);
            var ig = (Graphics2D) g.create();
            try {
                if (!bright) ig.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.4f));
                if (icon != null) icon.paintIcon(this, ig, x + 3, y + 5);
                else ig.drawImage(GameAssets.image("shield"), x + 4, y + 6, 22, 22, null);
            } finally { ig.dispose(); }
            g.setColor(color); g.drawString(text, x + 30, y + 23);
            return x + w;
        }
    }
}
