package nangor.gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicButtonUI;

final class GameTheme {
    static final Color PAPER = new Color(0xFFF4D7), INK = new Color(0x253629), FOREST = new Color(0x27513B);
    private GameTheme() { }

    @SuppressWarnings("serial")
    static JButton woodenButton(String text, Runnable action) {
        JButton button = new JButton(text) {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    int offset = isEnabled() && getModel().isPressed() ? 2 : 0;
                    boolean highlight = isEnabled() && (hasFocus() || getModel().isRollover());
                    if (!isEnabled()) g.setComposite(java.awt.AlphaComposite.SrcOver.derive(0.45f));
                    GameAssets.draw(g, highlight ? "menu-button-hover" : "intro-button", 0, offset, getWidth(), getHeight() - 4);
                    g.setFont(getFont()); g.setColor(highlight ? Color.WHITE : getForeground());
                    int width = g.getFontMetrics().stringWidth(getText());
                    int x = (getWidth() - width) / 2;
                    int y = (getHeight() + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2 + offset;
                    g.drawString(getText(), x, y);
                    if (highlight) {
                        g.fillRect(x, y + 5, width, 2);
                        g.fillPolygon(new int[]{x - 16, x - 10, x - 16}, new int[]{y - 12, y - 7, y - 2}, 3);
                    }
                } finally { g.dispose(); }
            }
        };
        button.setFont(GameAssets.font(28f)); button.setForeground(PAPER);
        button.setPreferredSize(new java.awt.Dimension(440, 100));
        button.setOpaque(false); button.setContentAreaFilled(false); button.setBorder(BorderFactory.createEmptyBorder());
        button.setFocusPainted(false); button.setRolloverEnabled(true);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.addActionListener(event -> action.run()); return button;
    }

    static void button(JButton button) {
        button.setForeground(INK); button.setBackground(PAPER); button.setRolloverEnabled(true);
        button.setFont(button.getFont().deriveFont(java.awt.Font.BOLD, 14f));
        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(FOREST, 2),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        button.setUI(new BasicButtonUI() {
            @Override public void update(Graphics graphics, JComponent component) {
                AbstractButton control = (AbstractButton) component;
                Color base = control.getBackground();
                graphics.setColor(!control.isEnabled() ? new Color(0xE0DACA) : control.getModel().isPressed()
                        ? base.darker() : control.getModel().isRollover() ? base.darker() : base);
                graphics.fillRect(0, 0, control.getWidth(), control.getHeight()); super.paint(graphics, component);
            }
            @Override protected void paintFocus(Graphics graphics, AbstractButton button, Rectangle view, Rectangle text, Rectangle icon) {
                Graphics2D g = (Graphics2D) graphics.create();
                try {
                    g.setColor(button.getBackground().equals(FOREST) ? PAPER : INK); g.setStroke(new java.awt.BasicStroke(2));
                    g.drawRect(4, 4, button.getWidth() - 9, button.getHeight() - 9);
                } finally { g.dispose(); }
            }
        });
    }
}
