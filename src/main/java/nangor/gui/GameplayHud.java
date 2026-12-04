package nangor.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.BiConsumer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Icon;
import nangor.core.bomb.BombType;
import nangor.core.GameSnapshot;
import nangor.core.GameState;

@SuppressWarnings("serial")
final class GameplayHud extends JPanel {
    private GameSnapshot snapshot;
    private final JPanel[] players = new JPanel[2];
    private final JLabel[] bombs = {new JLabel(), new JLabel()};
    private final JLabel[] bombArt = {new JLabel(), new JLabel()};
    private final JButton[][] arrows = new JButton[2][2];
    private final JLabel clock = new JLabel("05:00", JLabel.CENTER);
    private final JLabel status = new JLabel(" ", JLabel.CENTER);
    private final Icon[] portraits = {SwingRenderer.icon('P', 48), SwingRenderer.icon('2', 48)};
    private final Icon[] bombIcons = new Icon[BombType.values().length];

    GameplayHud(BiConsumer<Integer, Integer> selectBomb, Runnable openMenu) {
        super(new BorderLayout(8, 0)); setPreferredSize(new Dimension(784, 120)); setBackground(Theme.BG);
        getAccessibleContext().setAccessibleName("Status permainan");
        for (BombType type : BombType.values()) bombIcons[type.ordinal()] = SwingRenderer.icon(type.symbol, 32);
        JPanel row = new JPanel(new java.awt.GridBagLayout()); row.setOpaque(false);
        var constraints = new java.awt.GridBagConstraints(); constraints.fill = java.awt.GridBagConstraints.BOTH;
        for (int i = 0; i < 2; i++) {
            final int index = i;
            JPanel card = new JPanel(new BorderLayout()) {
                @Override protected void paintComponent(Graphics graphics) {
                    super.paintComponent(graphics);
                    if (snapshot == null || index >= snapshot.players().size()) return;
                    var p = snapshot.players().get(index); var g = (Graphics2D) graphics.create();
                    try {
                        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        if (index == 1) g.translate(Math.max(0, getWidth() - 260), 0);
                        portraits[index].paintIcon(this, g, 2, 2);
                        g.setColor(Theme.TEXT); g.setFont(GameAssets.font(17f)); g.drawString("Player " + (index + 1), 50, 20);
                        for (int h = 0; h < 5; h++) Sprites.heart(g, 56 + h * 13, 37, 12, h < p.lives() ? Theme.RED : Theme.PANEL_LIGHT);
                        g.setFont(GameAssets.font(18f)); g.setColor(Theme.TEXT);
                        g.drawString("Api " + p.range() + " / Speed " + p.speed() + "x", 4, 88);
                        g.setFont(GameAssets.font(16f));
                        g.drawString("Perisai " + (p.shieldCooldownMillis() == 0 ? "siap" : (p.shieldCooldownMillis() + 999) / 1000 + "s")
                                + " / Remote " + (p.remote() ? "siap" : "terkunci"), 4, 111);
                    } finally { g.dispose(); }
                }
            };
            card.setOpaque(false); card.setPreferredSize(new Dimension(260, 122));
            JPanel selector = new JPanel(new BorderLayout(2, 0)); selector.setOpaque(false);
            selector.setPreferredSize(new Dimension(124, 66));
            JPanel selectionRow = new JPanel(new BorderLayout()); selectionRow.setOpaque(false);
            for (int j = 0; j < 2; j++) {
                int delta = j == 0 ? -1 : 1;
                JButton arrow = control(j == 0 ? "<" : ">", () -> selectBomb.accept(index, delta));
                arrow.getAccessibleContext().setAccessibleName("P" + (index + 1) + (j == 0 ? " bomb sebelumnya" : " bomb berikutnya"));
                arrow.setPreferredSize(new Dimension(30, 30)); arrows[i][j] = arrow;
                arrow.setBorder(javax.swing.BorderFactory.createLineBorder(Theme.GOLD_DARK, 1));
                selectionRow.add(arrow, j == 0 ? BorderLayout.WEST : BorderLayout.EAST);
            }
            bombArt[i].setHorizontalAlignment(JLabel.CENTER); selectionRow.add(bombArt[i], BorderLayout.CENTER);
            bombs[i].setHorizontalAlignment(JLabel.CENTER); bombs[i].setFont(GameAssets.font(16f)); bombs[i].setForeground(Theme.TEXT);
            selector.add(selectionRow, BorderLayout.CENTER); selector.add(bombs[i], BorderLayout.SOUTH);
            JPanel slot = new JPanel(new BorderLayout()); slot.setOpaque(false); slot.add(selector, BorderLayout.NORTH);
            slot.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 126, 0, 0));
            card.add(slot, i == 0 ? BorderLayout.WEST : BorderLayout.EAST); players[i] = card;
            constraints.gridx = i == 0 ? 0 : 2; constraints.weightx = 1; constraints.weighty = 1;
            row.add(card, constraints);
        }
        JPanel center = new JPanel(new BorderLayout()); center.setOpaque(false); center.setPreferredSize(new Dimension(130, 92));
        clock.setFont(GameAssets.font(32f)); clock.setForeground(Theme.TEXT); center.add(clock, BorderLayout.CENTER);
        JLabel title = new JLabel("GREEN GARDEN", JLabel.CENTER); title.setFont(GameAssets.font(12f)); title.setForeground(Theme.GOLD);
        center.add(title, BorderLayout.NORTH);
        constraints.gridx = 1; constraints.weightx = 0; row.add(center, constraints);
        JButton menu = control("Menu", openMenu); menu.setToolTipText("Menu permainan (P / Escape)");
        menu.getAccessibleContext().setAccessibleName("Menu permainan");
        JPanel menuSlot = new JPanel(new BorderLayout()); menuSlot.setOpaque(false);
        menu.setPreferredSize(new Dimension(88, 40));
        menu.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(Theme.GOLD_DARK, 1),
                javax.swing.BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        menuSlot.add(menu, BorderLayout.NORTH);
        add(row, BorderLayout.CENTER); add(menuSlot, BorderLayout.EAST);
        status.setHorizontalAlignment(JLabel.RIGHT);
        status.setFont(GameAssets.font(18f)); status.setForeground(Theme.TEXT);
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
        if (previous == null || previous.secondsLeft() != next.secondsLeft()) {
            clock.setText(String.format(java.util.Locale.ROOT, "%02d:%02d", next.secondsLeft() / 60, next.secondsLeft() % 60));
            changed = true;
        }
        for (int i = 0; i < 2; i++) {
            boolean present = i < next.players().size();
            if (layoutChanged) {
                bombs[i].getParent().setVisible(present); players[i].repaint();
            }
            if (!present) continue;
            var p = next.players().get(i);
            var old = previous != null && i < previous.players().size() ? previous.players().get(i) : null;
            if (old == null || old.selected() != p.selected() || old.occupiedSlots() != p.occupiedSlots() || old.capacity() != p.capacity())
                bombs[i].setText(p.selected() + " " + p.occupiedSlots() + "/" + p.capacity());
            if (old == null || old.selected() != p.selected()) bombArt[i].setIcon(bombIcons[p.selected().ordinal()]);
            if (old == null || old.remote() != p.remote()) bombs[i].setToolTipText("Remote " + (p.remote() ? "siap" : "terkunci"));
            boolean enabled = next.state() == GameState.PLAYING && p.lives() > 0;
            for (JButton arrow : arrows[i]) if (arrow.isEnabled() != enabled) arrow.setEnabled(enabled);
            if (!sameDisplay(old, p)) { players[i].repaint(); changed = true; }
        }
        int hp = next.enemies().stream().filter(e -> e.kind().equals("DRACO")).mapToInt(GameSnapshot.EnemyView::health).sum();
        int oldHp = previous == null ? -1 : previous.enemies().stream().filter(e -> e.kind().equals("DRACO")).mapToInt(GameSnapshot.EnemyView::health).sum();
        if (previous == null || hp != oldHp || next.score() != previous.score() || next.bossPhase() != previous.bossPhase()
                || next.vulnerable() != previous.vulnerable() || !next.message().equals(previous.message())) {
            status.setText("Skor " + next.score() + " / Draco " + hp + "/8 / Fase " + next.bossPhase()
                    + (next.vulnerable() ? " / RENTAN" : "") + " / " + next.message());
            status.setToolTipText(status.getText()); changed = true;
        }
        snapshot = next;
        if (changed || layoutChanged) {
            StringBuilder description = new StringBuilder(next.state() + ", skor " + next.score() + ", waktu " + next.secondsLeft());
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

    private static boolean sameDisplay(GameSnapshot.PlayerView a, GameSnapshot.PlayerView b) {
        return a != null && a.lives() == b.lives() && a.capacity() == b.capacity() && a.occupiedSlots() == b.occupiedSlots()
                && a.range() == b.range() && a.speed() == b.speed() && a.selected() == b.selected() && a.remote() == b.remote()
                && (a.shieldCooldownMillis() + 999) / 1000 == (b.shieldCooldownMillis() + 999) / 1000;
    }
}
