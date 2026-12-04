package nangor.gui;

import java.awt.AWTEvent;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import javax.swing.JComponent;

@SuppressWarnings("serial")
final class MenuTransition extends JComponent {
    private static final long FADE_OUT = 400_000_000L, FADE_IN = 900_000_000L;
    private final Runnable showMenu;
    private long startedAt;
    private boolean running, revealed;
    private float darkness;

    MenuTransition(Runnable showMenu) {
        this.showMenu = showMenu;
        setOpaque(false); setFocusable(true); setFocusTraversalKeysEnabled(false); setVisible(false);
        enableEvents(AWTEvent.KEY_EVENT_MASK | AWTEvent.MOUSE_EVENT_MASK
                | AWTEvent.MOUSE_MOTION_EVENT_MASK | AWTEvent.MOUSE_WHEEL_EVENT_MASK);
    }

    void begin(long now) {
        if (running) return;
        startedAt = now; running = true; revealed = false; darkness = 0;
        setVisible(true); requestFocusInWindow(); repaint();
    }

    boolean running() { return running; }

    void advance(long now) {
        if (!running) return;
        long elapsed = Math.max(0, now - startedAt);
        if (elapsed >= FADE_OUT && !revealed) { revealed = true; showMenu.run(); }
        darkness = elapsed < FADE_OUT ? elapsed / (float) FADE_OUT
                : Math.max(0f, 1f - (elapsed - FADE_OUT) / (float) FADE_IN);
        if (elapsed >= FADE_OUT + FADE_IN) { running = false; setVisible(false); }
        repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        g.setColor(new Color(0, 0, 0, Math.round(darkness * 255)));
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    @Override protected void processKeyEvent(KeyEvent event) { event.consume(); }
    @Override protected void processMouseEvent(MouseEvent event) { event.consume(); }
    @Override protected void processMouseMotionEvent(MouseEvent event) { event.consume(); }
    @Override protected void processMouseWheelEvent(MouseWheelEvent event) { event.consume(); }
}
