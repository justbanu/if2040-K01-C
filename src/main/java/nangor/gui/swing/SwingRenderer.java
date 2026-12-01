package nangor.ui.swing;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import nangor.core.BombType;
import nangor.core.GameSnapshot;
import nangor.core.Renderer;
import nangor.core.ScoreBoard;
import nangor.runtime.KeyBindings;

/**
 * Tampilan GUI Swing (B01). Tombol dikirim ke antrean input dengan kode yang sama seperti terminal, jadi engine dan
 * game loop tidak tahu dari mana tombol datang. Tombol yang ditahan dikirim ulang tiap 70 ms agar dua pemain bisa
 * bergerak bersamaan pada mode co-op. Semua method render aman dipanggil dari thread game loop.
 */
public final class SwingRenderer implements Renderer {
    private static final String MOVE_KEYS = "wasdijkl";

    private final BlockingQueue<Integer> keys;
    private final ScoreBoard scores;
    private final Set<Integer> held = ConcurrentHashMap.newKeySet();
    private JFrame frame;
    private GameView view;
    private Timer repeater;

    public SwingRenderer(BlockingQueue<Integer> keys, ScoreBoard scores) {
        this.keys = keys;
        this.scores = scores;
        runOnEdt(this::build);
    }

    private void build() {
        frame = new JFrame("Nangor Blast");
        view = new GameView(k -> keys.offer(k), scores);
        frame.setContentPane(view);
        frame.setIconImage(icon());
        frame.pack();
        frame.setMinimumSize(new java.awt.Dimension(640, 560));
        frame.setLocationRelativeTo(null);
        // Menutup jendela = minta game loop berhenti lewat tombol EOF (skor tersimpan, thread dibersihkan).
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { keys.offer(KeyBindings.EOF); }
            @Override public void windowDeactivated(WindowEvent e) { held.clear(); }
        });
        frame.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_F11) { toggleMaximized(); return; }
                int code = translate(e);
                if (code >= 0 && held.add(code)) keys.offer(code); // auto-repeat OS diabaikan; pengulangan diatur timer
            }
            @Override public void keyReleased(KeyEvent e) {
                int code = translate(e);
                if (code >= 0) held.remove(code);
            }
        });
        repeater = new Timer(70, e -> {
            if (view.screen() != GameView.Screen.GAME) return;
            for (int k : held) if (isMovement(k)) keys.offer(k);
        });
        repeater.start();
        frame.setVisible(true);
        frame.requestFocus();
    }

    static boolean isMovement(int k) {
        return (k >= KeyBindings.UP && k <= KeyBindings.LEFT) || (k < 1000 && MOVE_KEYS.indexOf(k) >= 0);
    }

    /** Menerjemahkan KeyEvent ke kode yang dipahami {@code InputMapper}/{@code KeyBindings}; -1 bila diabaikan. */
    static int translate(KeyEvent e) {
        return switch (e.getKeyCode()) {
            case KeyEvent.VK_UP -> KeyBindings.UP;
            case KeyEvent.VK_RIGHT -> KeyBindings.RIGHT;
            case KeyEvent.VK_DOWN -> KeyBindings.DOWN;
            case KeyEvent.VK_LEFT -> KeyBindings.LEFT;
            case KeyEvent.VK_ENTER -> '\n';
            case KeyEvent.VK_ESCAPE -> 'p'; // Esc = pause / lanjut
            case KeyEvent.VK_SPACE -> ' ';
            case KeyEvent.VK_SHIFT, KeyEvent.VK_CONTROL, KeyEvent.VK_ALT, KeyEvent.VK_META, KeyEvent.VK_CAPS_LOCK -> -1;
            default -> {
                char c = e.getKeyChar();
                if (c == KeyEvent.CHAR_UNDEFINED) yield -1;
                if (c == 3) yield KeyBindings.CTRL_C;
                yield c < 32 ? -1 : Character.toLowerCase(c);
            }
        };
    }

    private void toggleMaximized() {
        frame.setExtendedState(frame.getExtendedState() == JFrame.MAXIMIZED_BOTH ? JFrame.NORMAL : JFrame.MAXIMIZED_BOTH);
    }

    private static BufferedImage icon() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x1A2030));
        g.fillRoundRect(0, 0, 64, 64, 16, 16);
        Sprites.bomb(g, 64, BombType.NORMAL, 0.3, false, 1);
        g.dispose();
        return img;
    }

    private static void runOnEdt(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) { r.run(); return; }
        try {
            SwingUtilities.invokeAndWait(r);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Dibatalkan saat membuka jendela", e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Gagal membuka jendela: " + e.getCause(), e.getCause());
        }
    }

    // ---------------------------------------------------------------- Renderer

    @Override public void renderMenu(int selected) { view.show(GameView.Screen.MENU, selected); }
    @Override public void renderHowToPlay() { view.show(GameView.Screen.HELP); }
    @Override public void renderGame(GameSnapshot s) { view.show(GameView.Screen.GAME, s); }
    @Override public void renderPause(int selected) { view.show(GameView.Screen.PAUSE, selected); }
    @Override public void renderGameOver(GameSnapshot s) { view.show(GameView.Screen.OVER, s); }
    @Override public void renderError(String message) { view.showError(message); }

    @Override
    public void close() {
        SwingUtilities.invokeLater(() -> {
            if (repeater != null) repeater.stop();
            if (frame != null) frame.dispose();
        });
    }

    /** Untuk tes dan tangkapan layar. */
    JFrame frame() { return frame; }

    GameView view() { return view; }
}
