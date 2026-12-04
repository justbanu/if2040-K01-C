package nangor.gui;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RadialGradientPaint;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.AbstractAction;
import javax.swing.KeyStroke;
import javax.swing.JLabel;
import java.awt.GridBagConstraints;
import java.awt.Insets;

@SuppressWarnings("serial")
final class IntroScreen extends JPanel {
    private static final long BACKGROUND_FADE = 1_200_000_000L, BUTTON_DELAY = 900_000_000L, BUTTON_FADE = 600_000_000L;
    private final JButton start;
    private final JButton exit;
    private boolean started;
    private long startedAt;
    private float backgroundAlpha, buttonAlpha;

    IntroScreen(Runnable continueToMenu, Runnable closeWindow) {
        super(new GridBagLayout()); setBackground(Color.BLACK);
        getAccessibleContext().setAccessibleName("Pembuka Green Garden");
        JLabel logo = new JLabel(GameAssets.icon("logo", 440, 176));
        logo.getAccessibleContext().setAccessibleName("Nangor Blast");
        start = woodenButton("Mulai Permainan", continueToMenu);
        exit = woodenButton("Keluar", closeWindow);
        GridBagConstraints layout = new GridBagConstraints(); layout.gridx = 0; layout.gridy = 0;
        layout.insets = new Insets(0, 0, 20, 0); add(logo, layout);
        layout.gridy = 1; layout.insets = new Insets(0, 0, 8, 0); add(start, layout);
        layout.gridy = 2; layout.insets = new Insets(0, 0, 0, 0); add(exit, layout);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ENTER"), "continue");
        getActionMap().put("continue", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent event) {
                if (exit.hasFocus()) exit.doClick(); else start.doClick();
            }
        });
    }

    private JButton woodenButton(String text, Runnable action) {
        JButton button = GameTheme.woodenButton(text, () -> {
            start.setEnabled(false); exit.setEnabled(false); action.run();
        });
        button.setEnabled(false); button.setVisible(false);
        return button;
    }

    JButton button() { return start; }
    JButton exitButton() { return exit; }

    void reset() {
        started = false; backgroundAlpha = 0; buttonAlpha = 0;
        start.setEnabled(false); exit.setEnabled(false); start.setVisible(false); exit.setVisible(false);
        revalidate(); repaint();
    }

    void advance(long now) {
        if (start.isEnabled()) return;
        if (!started) { startedAt = now; started = true; }
        long elapsed = Math.max(0, now - startedAt);
        backgroundAlpha = Math.min(1f, elapsed / (float) BACKGROUND_FADE);
        buttonAlpha = Math.max(0f, Math.min(1f, (elapsed - BUTTON_DELAY) / (float) BUTTON_FADE));
        start.setVisible(buttonAlpha > 0);
        exit.setVisible(buttonAlpha > 0);
        if (buttonAlpha >= 1) { start.setEnabled(true); exit.setEnabled(true); start.requestFocusInWindow(); }
        revalidate(); repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (getWidth() == 0 || getHeight() == 0) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            var background = GameAssets.image("intro-background");
            double scale = Math.max(getWidth() / (double) background.getWidth(), getHeight() / (double) background.getHeight());
            int width = (int) Math.ceil(background.getWidth() * scale), height = (int) Math.ceil(background.getHeight() * scale);
            g.setComposite(AlphaComposite.SrcOver.derive(backgroundAlpha));
            g.drawImage(background, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
            g.setComposite(AlphaComposite.SrcOver); g.setColor(new Color(0, 0, 0, 140));
            g.fillRect(0, 0, getWidth(), getHeight());
            // Keep the center darker so the wooden button remains the focal point.
            g.setPaint(new RadialGradientPaint(getWidth() / 2f, getHeight() / 2f,
                    Math.max(getWidth(), getHeight()) * 0.6f, new float[]{0, 1},
                    new Color[]{new Color(0, 0, 0, 120), new Color(0, 0, 0, 0)}));
            g.fillRect(0, 0, getWidth(), getHeight());
        } finally { g.dispose(); }
    }

    @Override protected void paintChildren(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try { g.setComposite(AlphaComposite.SrcOver.derive(buttonAlpha)); super.paintChildren(g); }
        finally { g.dispose(); }
    }
}
