package nangor.ui.swing;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.IntConsumer;
import javax.swing.JPanel;
import javax.swing.Timer;
import nangor.core.GameSnapshot;
import nangor.core.GameSnapshot.BombView;
import nangor.core.GameSnapshot.BossView;
import nangor.core.GameSnapshot.EnemyView;
import nangor.core.GameSnapshot.ExplosionView;
import nangor.core.GameSnapshot.Fx;
import nangor.core.GameSnapshot.PlayerView;
import nangor.core.GameSnapshot.PowerUpView;
import nangor.core.GameState;
import nangor.core.MenuOption;
import nangor.core.Position;
import nangor.core.PowerUpType;
import nangor.core.ScoreBoard;
import nangor.core.enemy.DracoState;
import nangor.ui.Hud;

/**
 * Kanvas utama GUI. Model (snapshot, layar aktif) ditulis oleh thread game loop lewat field volatile; seluruh
 * animasi (interpolasi posisi, partikel, getaran layar) hidup di thread EDT dan digerakkan timer 60 fps.
 */
final class GameView extends JPanel {
    enum Screen { MENU, HELP, GAME, PAUSE, OVER }

    static final int TILE = 56, COLS = 14, ROWS = 10, BX = 16, BY = 78;
    static final int MAX_LIVES = 5, MAX_BOMBS = 3;
    static final int W = COLS * TILE + 2 * BX, H = BY + ROWS * TILE + 86;

    private record Button(Rectangle2D area, String label, String hint, int key) { }

    private record FxItem(Fx fx, String text) { }

    // ---- model dari thread game loop ----
    private volatile Screen screen = Screen.MENU;
    private volatile GameSnapshot snap;
    private volatile int selected;
    private volatile String error = "";
    private volatile long errorUntilMs;
    private volatile int lastKill;
    private volatile long screenSinceNanos = System.nanoTime();
    private final ConcurrentLinkedQueue<FxItem> pendingFx = new ConcurrentLinkedQueue<>();

    // ---- state animasi (hanya EDT) ----
    private final Particles particles = new Particles();
    private final Map<String, Point2D.Double> shown = new HashMap<>();
    private final Set<String> moving = new HashSet<>();
    private List<Button> buttons = List.of();
    private int hover = -1;
    private double time, shake, hitFlash;
    private long lastNanos = System.nanoTime();
    private double scale = 1, offX, offY;

    private final IntConsumer keySink;
    private final ScoreBoard scores;

    GameView(IntConsumer keySink, ScoreBoard scores) {
        this.keySink = keySink;
        this.scores = scores;
        setPreferredSize(new Dimension(W, H));
        setBackground(Theme.BG);
        setFocusable(true);
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { hover = hit(e); }
            @Override public void mouseExited(MouseEvent e) { hover = -1; }
            @Override public void mouseClicked(MouseEvent e) {
                if (screen == Screen.HELP) { keySink.accept('x'); return; }
                int i = hit(e);
                if (i >= 0) keySink.accept(buttons.get(i).key());
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        new Timer(16, e -> tick()).start();
    }

    // ================================================================== dipanggil dari thread game loop

    void show(Screen s) {
        if (s != screen) { screen = s; screenSinceNanos = System.nanoTime(); }
    }

    void show(Screen s, int sel) { selected = sel; show(s); }

    void show(Screen s, GameSnapshot snapshot) {
        if (snapshot != null) {
            int delta = snapshot.killScore() - lastKill;
            lastKill = snapshot.killScore();
            long downs = snapshot.effects().stream().filter(f -> f.kind() == GameSnapshot.FxKind.ENEMY_DOWN).count();
            for (Fx f : snapshot.effects()) {
                String text = f.kind() == GameSnapshot.FxKind.ENEMY_DOWN && delta > 0 && downs > 0 ? "+" + delta / downs : null;
                pendingFx.add(new FxItem(f, text));
            }
            if (pendingFx.size() > 200) pendingFx.clear();
            snap = snapshot;
        }
        show(s);
    }

    void showError(String message) {
        error = message == null ? "" : message;
        errorUntilMs = error.isEmpty() ? 0 : System.currentTimeMillis() + 3000;
    }

    // ================================================================== animasi

    private static double px(double tx) { return BX + (tx + 0.5) * TILE; }

    private static double py(double ty) { return BY + (ty + 0.5) * TILE; }

    private void tick() {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - lastNanos) / 1e9);
        lastNanos = now;
        time += dt;
        shake = Math.max(0, shake - dt * 14);
        hitFlash = Math.max(0, hitFlash - dt * 2.2);
        for (FxItem item; (item = pendingFx.poll()) != null; ) spawn(item);
        GameSnapshot s = snap;
        if (s != null && (screen == Screen.GAME || screen == Screen.PAUSE || screen == Screen.OVER)) follow(s, dt);
        if (screen == Screen.OVER && s != null && s.state() == GameState.WIN && time % 8 < 3.5) particles.confetti(W);
        particles.update(dt);
        repaint();
    }

    private void spawn(FxItem item) {
        double x = px(item.fx().x()), y = py(item.fx().y());
        switch (item.fx().kind()) {
            case EXPLOSION -> { particles.burstFire(x, y); shake = Math.max(shake, 5); }
            case BLOCK_BREAK -> particles.burstChips(x, y);
            case HIT -> { particles.burstHit(x, y); hitFlash = 1; shake = Math.max(shake, 9); }
            case PICKUP -> particles.burstSparkle(x, y, Theme.GOLD);
            case ENEMY_DOWN -> { particles.burstPuff(x, y, new Color(0xE0505A)); if (item.text() != null) particles.text(x - 12, y - 14, item.text(), Theme.GOLD); }
            case BOSS_HIT -> { particles.burstStar(x, y); shake = Math.max(shake, 8); }
            case KICK -> particles.dust(x, y + TILE * 0.3);
            case WIN, LOSE -> { }
        }
    }

    /** Menggeser posisi tampil mendekati posisi sebenarnya (gerak halus antar-tile). */
    private void follow(GameSnapshot s, double dt) {
        double k = 1 - Math.exp(-dt * 20);
        Set<String> alive = new HashSet<>();
        moving.clear();
        for (PlayerView p : s.players()) follow("p" + p.index(), p.pos(), k, alive);
        for (EnemyView e : s.enemies()) follow("e" + e.id(), e.pos(), k, alive);
        if (s.boss() != null) follow("boss", s.boss().pos(), k * 0.7, alive);
        for (BombView b : s.bombs()) follow("b" + b.id(), b.pos(), 1 - Math.exp(-dt * 26), alive);
        shown.keySet().retainAll(alive);
    }

    private void follow(String key, Position target, double k, Set<String> alive) {
        alive.add(key);
        Point2D.Double p = shown.get(key);
        if (p == null || Math.abs(p.x - target.x()) + Math.abs(p.y - target.y()) > 3.2) {
            shown.put(key, new Point2D.Double(target.x(), target.y()));
            return;
        }
        p.x += (target.x() - p.x) * k;
        p.y += (target.y() - p.y) * k;
        if (Math.abs(target.x() - p.x) + Math.abs(target.y() - p.y) > 0.04) moving.add(key);
    }

    private Point2D.Double at(String key, Position fallback) {
        Point2D.Double p = shown.get(key);
        return p != null ? p : new Point2D.Double(fallback.x(), fallback.y());
    }

    // ================================================================== gambar

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Theme.BG);
        g.fillRect(0, 0, getWidth(), getHeight());
        scale = Math.min(getWidth() / (double) W, getHeight() / (double) H);
        offX = (getWidth() - W * scale) / 2;
        offY = (getHeight() - H * scale) / 2;
        g.translate(offX, offY);
        g.scale(scale, scale);
        g.setClip(0, 0, W, H);

        buttons = new ArrayList<>();
        switch (screen) {
            case MENU -> drawMenu(g);
            case HELP -> drawHelp(g);
            case GAME -> drawGame(g);
            case PAUSE -> { drawGame(g); drawPause(g); }
            case OVER -> { drawGame(g); drawGameOver(g); }
        }
        drawErrorBanner(g);
        double fade = Math.min(1, (System.nanoTime() - screenSinceNanos) / 2.5e8);
        if (fade < 1) { g.setColor(new Color(0, 0, 0, (int) (255 * (1 - fade)))); g.fillRect(0, 0, W, H); }
        g.dispose();
    }

    // ---------------------------------------------------------------- permainan

    private void drawGame(Graphics2D g) {
        GameSnapshot s = snap;
        drawBackdrop(g, 0.3);
        if (s == null) return;
        drawHud(g, s);

        Graphics2D b = (Graphics2D) g.create();
        if (shake > 0.1) b.translate((Math.random() - 0.5) * shake, (Math.random() - 0.5) * shake);
        b.setClip(BX - 2, BY - 2, COLS * TILE + 4, ROWS * TILE + 4);
        drawBoard(b, s);
        particles.draw(b);
        b.dispose();

        if (hitFlash > 0) {
            g.setPaint(new RadialGradientPaint(new Point2D.Double(W / 2.0, H / 2.0), (float) (W * 0.75), new float[] {0.45f, 1f},
                    new Color[] {new Color(255, 40, 40, 0), new Color(255, 30, 30, (int) (170 * hitFlash))}));
            g.fillRect(0, 0, W, H);
        }
        drawBottom(g, s);
    }

    private void drawBackdrop(Graphics2D g, double dim) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x151B2A), 0, H, new Color(0x0B0E15)));
        g.fillRect(0, 0, W, H);
        for (int i = 0; i < 18; i++) { // titik cahaya melayang
            double x = (i * 137.5 + time * (6 + i % 5)) % W, y = H - ((i * 71.3 + time * (10 + i % 7) * 1.5) % H);
            g.setColor(new Color(255, 200, 80, (int) (30 + 25 * Math.sin(time + i))));
            g.fill(new Ellipse2D.Double(x, y, 3 + i % 3, 3 + i % 3));
        }
        if (dim > 0) { g.setColor(new Color(0, 0, 0, (int) (60 * dim))); g.fillRect(0, 0, W, H); }
    }

    private void drawBoard(Graphics2D g, GameSnapshot s) {
        boolean exitOpen = s.enemiesLeft() == 0;
        // bingkai papan
        g.setColor(new Color(0, 0, 0, 120));
        g.fill(new RoundRectangle2D.Double(BX - 6, BY - 6, COLS * TILE + 12, ROWS * TILE + 12, 16, 16));

        for (int y = 0; y < s.rows(); y++) {
            for (int x = 0; x < s.cols(); x++) {
                Graphics2D t = (Graphics2D) g.create();
                t.translate(BX + x * TILE, BY + y * TILE);
                char c = s.terrainAt(x, y);
                Sprites.floor(t, TILE, x, y);
                switch (c) {
                    case '#' -> Sprites.wall(t, TILE, x, y);
                    case 'D' -> Sprites.crate(t, TILE);
                    case 'R' -> Sprites.reinforced(t, TILE, time);
                    case 'X' -> Sprites.exit(t, TILE, time, exitOpen);
                    default -> { }
                }
                t.dispose();
            }
        }
        for (Position p : s.warningTiles()) tile(g, p, t -> Sprites.warning(t, TILE, time));
        for (PowerUpView u : s.powerUps()) tile(g, u.pos(), t -> Sprites.powerUp(t, TILE, u.type(), time, (int) u.id()));
        for (BombView b : s.bombs()) {
            Point2D.Double d = at("b" + b.id(), b.pos());
            tileAt(g, d.x, d.y, t -> Sprites.bomb(t, TILE, b.type(), b.fuse(), b.sliding(), time));
        }
        for (Position p : s.attackTiles()) tile(g, p, t -> Sprites.attackFlame(t, TILE, time, p.x() * 7 + p.y()));

        // entitas bergerak, diurutkan menurut baris agar tumpang-tindih terlihat benar
        record Draw(double y, Runnable draw) { }
        List<Draw> list = new ArrayList<>();
        for (EnemyView e : s.enemies()) {
            Point2D.Double d = at("e" + e.id(), e.pos());
            list.add(new Draw(d.y, () -> tileAt(g, d.x, d.y, t -> Sprites.slime(t, TILE, e.chaser(), e.chasing(), time, e.id()))));
        }
        BossView boss = s.boss();
        if (boss != null && boss.health() > 0) {
            Point2D.Double d = at("boss", boss.pos());
            Position near = nearestPlayer(s, boss.pos());
            nangor.core.Direction face = near == null ? nangor.core.Direction.DOWN : directionTo(boss.pos(), near);
            boolean warn = boss.state() == DracoState.WARNING;
            list.add(new Draw(d.y + 0.01, () -> tileAt(g, d.x, d.y, t -> Sprites.dragon(t, TILE, face, boss.vulnerable(), boss.phase(), warn, time))));
        }
        for (PlayerView p : s.players()) {
            if (!p.alive()) continue;
            Point2D.Double d = at("p" + p.index(), p.pos());
            boolean blink = p.invulnerable() && (int) (time * 12) % 2 == 0;
            boolean mv = moving.contains("p" + p.index());
            list.add(new Draw(d.y + 0.02, () -> {
                Graphics2D t = (Graphics2D) g.create();
                if (blink) t.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
                tileAt(t, d.x, d.y, tt -> Sprites.player(tt, TILE, p.index(), p.facing(), time, mv));
                t.dispose();
            }));
        }
        list.sort(Comparator.comparingDouble(Draw::y));
        for (Draw d : list) d.draw().run();

        for (ExplosionView e : s.explosions()) {
            int seed = 0;
            for (Position p : e.tiles()) { final int sd = seed++; tile(g, p, t -> Sprites.explosionTile(t, TILE, e.progress(), time, sd)); }
        }
        if (s.coop()) { // penanda P1/P2 di atas kepala
            for (PlayerView p : s.players()) {
                if (!p.alive()) continue;
                Point2D.Double d = at("p" + p.index(), p.pos());
                g.setFont(Theme.sans(Font.BOLD, 13));
                g.setColor(p.index() == 0 ? Theme.BLUE : Theme.CYAN);
                g.drawString("P" + (p.index() + 1), (float) (px(d.x) - 9), (float) (py(d.y) - TILE * 0.5 - 2));
            }
        }
    }

    private interface TileDraw { void draw(Graphics2D g); }

    private void tile(Graphics2D g, Position p, TileDraw d) { tileAt(g, p.x(), p.y(), d); }

    private void tileAt(Graphics2D g, double tx, double ty, TileDraw d) {
        Graphics2D t = (Graphics2D) g.create();
        t.translate(BX + tx * TILE, BY + ty * TILE);
        d.draw(t);
        t.dispose();
    }

    private static Position nearestPlayer(GameSnapshot s, Position from) {
        Position best = null;
        for (PlayerView p : s.players()) if (p.alive() && (best == null || p.pos().manhattan(from) < best.manhattan(from))) best = p.pos();
        return best;
    }

    private static nangor.core.Direction directionTo(Position a, Position b) {
        int dx = b.x() - a.x(), dy = b.y() - a.y();
        if (Math.abs(dx) >= Math.abs(dy) && dx != 0) return dx > 0 ? nangor.core.Direction.RIGHT : nangor.core.Direction.LEFT;
        return dy > 0 ? nangor.core.Direction.DOWN : dy < 0 ? nangor.core.Direction.UP : nangor.core.Direction.DOWN;
    }

    // ---------------------------------------------------------------- HUD

    private void drawHud(Graphics2D g, GameSnapshot s) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x222B42), 0, BY - 10, new Color(0x161C2C)));
        g.fill(new RoundRectangle2D.Double(BX - 6, 6, COLS * TILE + 12, BY - 16, 16, 16));

        g.setFont(Theme.sans(Font.BOLD, 17));
        g.setColor(Theme.GOLD);
        g.drawString(s.stationName().toUpperCase() + (s.coop() ? "  •  CO-OP" : ""), BX + 6, 29);

        boolean low = s.timeLeft() <= 30;
        g.setFont(Theme.mono(Font.BOLD, 30));
        g.setColor(low && (int) (this.time * 3) % 2 == 0 ? Theme.RED : Theme.TEXT);
        center(g, Hud.formatTime(s.timeLeft()), W / 2.0, 36);

        g.setFont(Theme.mono(Font.BOLD, 26));
        g.setColor(Theme.TEXT);
        String score = String.format("%06d", s.score());
        g.drawString(score, W - BX - 8 - g.getFontMetrics().stringWidth(score), 36);

        for (PlayerView p : s.players()) {
            int ox = !s.coop() || p.index() == 0 ? BX + 6 : W / 2 + 10;
            drawPlayerHud(g, s, p, ox, 52);
        }
    }

    private void drawPlayerHud(Graphics2D g, GameSnapshot s, PlayerView p, int x, int y) {
        if (s.coop()) {
            g.setFont(Theme.sans(Font.BOLD, 12));
            g.setColor(p.index() == 0 ? Theme.BLUE : Theme.CYAN);
            g.drawString("P" + (p.index() + 1), x, y + 9);
            x += 24;
        }
        for (int i = 0; i < MAX_LIVES; i++) {
            Sprites.heart(g, x + i * 17 + 7, y + 5, 8.5, i < p.lives() ? Theme.RED : new Color(255, 255, 255, 38));
        }
        int bx = x + 5 * 17 + 8;
        for (int i = 0; i < MAX_BOMBS; i++) {
            if (i < p.bombCapacity()) Sprites.miniBomb(g, bx + i * 18 + 6, y + 5, 6.5, i < p.bombCapacity() - p.activeBombs(), new Color(0xE8ECF5));
        }
        int tx = bx + 3 * 18 + 8;
        g.setFont(Theme.sans(Font.BOLD, 12));
        g.setColor(Theme.MUTED);
        g.drawString("R" + p.range() + "  ⚡" + p.speedPercent() + "%", tx, y + 9);
        String sel = p.selected().name().charAt(0) + p.selected().name().substring(1).toLowerCase();
        int bw = g.getFontMetrics().stringWidth(sel) + 14;
        int sx = tx + 74;
        Color c = switch (p.selected()) { case NORMAL -> Theme.MUTED; case PUMPED -> new Color(0xFF8A3D); case REMOTE -> Theme.PURPLE; };
        g.setColor(Theme.alpha(c, 70));
        g.fill(new RoundRectangle2D.Double(sx, y - 6, bw, 20, 10, 10));
        g.setColor(c);
        g.drawString(sel, sx + 7, y + 9);
        if (p.remoteUnlocked()) { g.setColor(Theme.PURPLE); g.drawString("◉", sx + bw + 6, y + 9); }
    }

    private void drawBottom(Graphics2D g, GameSnapshot s) {
        int y0 = BY + ROWS * TILE + 10;
        g.setPaint(new GradientPaint(0, y0, new Color(0x1B2236), 0, H, new Color(0x121724)));
        g.fill(new RoundRectangle2D.Double(BX - 6, y0, COLS * TILE + 12, H - y0 - 6, 16, 16));

        BossView b = s.boss();
        if (b != null) {
            double bw = 440, bx = (W - bw) / 2, by = y0 + 26;
            g.setFont(Theme.sans(Font.BOLD, 14));
            g.setColor(b.health() <= 0 ? Theme.GREEN : Theme.TEXT);
            g.drawString(b.name().toUpperCase() + (b.health() > 0 ? "  •  FASE " + b.phase() : "  •  DIKALAHKAN"), (float) bx, (float) (by - 8));
            g.setColor(new Color(255, 255, 255, 30));
            g.fill(new RoundRectangle2D.Double(bx, by, bw, 16, 10, 10));
            double frac = b.maxHealth() == 0 ? 0 : (double) b.health() / b.maxHealth();
            Color hp = b.phase() == 2 ? Theme.RED : Theme.GREEN;
            g.setPaint(new GradientPaint(0, (float) by, hp.brighter(), 0, (float) (by + 16), hp.darker()));
            g.fill(new RoundRectangle2D.Double(bx, by, bw * frac, 16, 10, 10));
            g.setColor(new Color(0, 0, 0, 90));
            g.setStroke(new BasicStroke(1.5f));
            for (int i = 1; i < b.maxHealth(); i++) g.draw(new java.awt.geom.Line2D.Double(bx + bw * i / b.maxHealth(), by, bx + bw * i / b.maxHealth(), by + 16));
            if (b.health() > 0 && (b.vulnerable() || !b.attack().isEmpty())) {
                String text = b.vulnerable() ? "RENTAN! SERANG SEKARANG" : "! " + b.attack().toUpperCase();
                g.setFont(Theme.sans(Font.BOLD, 15));
                int a255 = (int) (170 + 85 * Math.sin(time * (b.vulnerable() ? 10 : 14)));
                g.setColor(Theme.alpha(b.vulnerable() ? Theme.GOLD : Theme.RED, a255));
                g.drawString(text, (float) (bx + bw - g.getFontMetrics().stringWidth(text)), (float) (by - 8));
            }
        }
        g.setFont(Theme.sans(Font.PLAIN, 12));
        g.setColor(Theme.MUTED);
        g.drawString("Musuh tersisa: " + s.enemiesLeft(), BX + 4, y0 + 18);
        String hint = "P pause  •  B bomb  •  Q detonate";
        g.drawString(hint, W - BX - 4 - g.getFontMetrics().stringWidth(hint), y0 + 62);
        if (s.message() != null) {
            g.setFont(Theme.sans(Font.BOLD, 16));
            FontMetrics fm = g.getFontMetrics();
            int mw = fm.stringWidth(s.message()) + 36;
            double my = y0 + 54;
            g.setColor(new Color(0, 0, 0, 150));
            g.fill(new RoundRectangle2D.Double((W - mw) / 2.0, my - 20, mw, 30, 16, 16));
            g.setColor(Theme.GOLD);
            center(g, s.message(), W / 2.0, my);
        }
    }

    // ---------------------------------------------------------------- menu

    private void drawMenu(Graphics2D g) {
        drawBackdrop(g, 0);
        for (int i = 0; i < 9; i++) { // bom dan ledakan dekoratif
            double x = 60 + (i * 97.3) % (W - 120), y = H - ((time * (24 + i * 6) + i * 120) % (H + 80)) + 40;
            Graphics2D t = (Graphics2D) g.create();
            t.translate(x, y);
            t.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.22f));
            Sprites.bomb(t, 54, i % 3 == 0 ? nangor.core.BombType.PUMPED : nangor.core.BombType.NORMAL, 0.3, false, time + i);
            t.dispose();
        }
        g.setFont(Theme.sans(Font.BOLD, 76));
        gradientText(g, "NANGOR BLAST", W / 2.0, 150, Theme.GOLD, new Color(0xFF6A2F));
        g.setFont(Theme.sans(Font.PLAIN, 18));
        g.setColor(Theme.MUTED);
        center(g, "Bantu Deeper menyelidiki lorong bawah tanah Nangor Falls", W / 2.0, 186);

        MenuOption[] opts = MenuOption.values();
        double bw = 460, bh = 52, gap = 12, x = (W - bw) / 2, y0 = 218;
        for (int i = 0; i < opts.length; i++) {
            Rectangle2D r = new Rectangle2D.Double(x, y0 + i * (bh + gap), bw, bh);
            buttons.add(new Button(r, (i + 1) + "   " + opts[i].label(), opts[i].hint(), '1' + i));
        }
        int active = hover >= 0 ? hover : selected;
        for (int i = 0; i < buttons.size(); i++) drawButton(g, buttons.get(i), i == active);

        List<Integer> top = scores.top();
        g.setFont(Theme.sans(Font.BOLD, 13));
        g.setColor(Theme.MUTED);
        String hs = top.isEmpty() ? "Belum ada skor tersimpan" : "HIGH SCORE   " + String.join("   ", top.stream().limit(3).map(v -> String.format("%06d", v)).toList());
        center(g, hs, W / 2.0, H - 40);
        g.setFont(Theme.sans(Font.PLAIN, 12));
        center(g, "Klik, atau tekan 1-6 / W-S + Enter", W / 2.0, H - 20);
    }

    private void drawButton(Graphics2D g, Button b, boolean active) {
        Rectangle2D r = b.area();
        RoundRectangle2D rr = new RoundRectangle2D.Double(r.getX(), r.getY(), r.getWidth(), r.getHeight(), 18, 18);
        g.setColor(new Color(0, 0, 0, 80));
        g.fill(new RoundRectangle2D.Double(r.getX(), r.getY() + 4, r.getWidth(), r.getHeight(), 18, 18));
        if (active) g.setPaint(new GradientPaint(0, (float) r.getY(), Theme.GOLD, 0, (float) (r.getY() + r.getHeight()), Theme.GOLD_DARK));
        else g.setPaint(new GradientPaint(0, (float) r.getY(), Theme.PANEL_LIGHT, 0, (float) (r.getY() + r.getHeight()), Theme.PANEL));
        g.fill(rr);
        g.setColor(active ? new Color(255, 255, 255, 120) : new Color(255, 255, 255, 25));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(rr);
        g.setFont(Theme.sans(Font.BOLD, 21));
        g.setColor(active ? new Color(0x2A1B00) : Theme.TEXT);
        if (b.hint().isEmpty()) center(g, b.label(), r.getCenterX(), r.getY() + 34);
        else g.drawString(b.label(), (float) (r.getX() + 22), (float) (r.getY() + 26));
        if (!b.hint().isEmpty()) {
            g.setFont(Theme.sans(Font.PLAIN, 12));
            g.setColor(active ? new Color(0x5A3C00) : Theme.MUTED);
            g.drawString(b.hint(), (float) (r.getX() + 22), (float) (r.getY() + 44));
        }
    }

    // ---------------------------------------------------------------- bantuan

    private void drawHelp(Graphics2D g) {
        drawBackdrop(g, 0.2);
        card(g, 40, 30, W - 80, H - 60);
        g.setFont(Theme.sans(Font.BOLD, 34));
        g.setColor(Theme.GOLD);
        g.drawString("HOW TO PLAY", 72, 82);
        g.setFont(Theme.sans(Font.PLAIN, 15));
        g.setColor(Theme.TEXT);
        g.drawString("Kalahkan 5 musuh dan boss Draco, lalu masuk portal (X) sebelum waktu 5 menit habis.", 72, 112);
        g.setColor(Theme.MUTED);
        g.drawString("Ledakan bombmu sendiri juga melukaimu. Nyawa awal 3 (maks. 5).", 72, 134);

        keyRow(g, 72, 170, "PLAYER 1", new String[] {"W", "A", "S", "D"}, "gerak", Theme.BLUE);
        keyRow(g, 72, 214, "", new String[] {"B", "␣"}, "pasang bomb", Theme.BLUE);
        keyRow(g, 72, 258, "", new String[] {"1", "2", "3"}, "Normal / Pumped / Remote", Theme.BLUE);
        keyRow(g, 72, 302, "", new String[] {"Q", "P"}, "detonate remote / pause", Theme.BLUE);
        keyRow(g, 440, 170, "PLAYER 2", new String[] {"I", "J", "K", "L"}, "gerak (co-op)", Theme.CYAN);
        keyRow(g, 440, 214, "", new String[] {"U", "↵"}, "pasang bomb", Theme.CYAN);
        keyRow(g, 440, 258, "", new String[] {"7", "8", "9"}, "Normal / Pumped / Remote", Theme.CYAN);
        keyRow(g, 440, 302, "", new String[] {"M"}, "detonate remote", Theme.CYAN);

        int y = 360;
        g.setFont(Theme.sans(Font.BOLD, 16));
        g.setColor(Theme.GOLD);
        g.drawString("BOMB", 72, y);
        legend(g, 72, y + 18, nangor.core.BombType.NORMAL, "Normal  •  3 detik");
        legend(g, 272, y + 18, nangor.core.BombType.PUMPED, "Pumped  •  4,5 dtk, +2 range, pecahkan blok biru");
        legend(g, 640, y + 18, nangor.core.BombType.REMOTE, "Remote  •  butuh item, meledak saat Q");
        g.setFont(Theme.sans(Font.BOLD, 16));
        g.setColor(Theme.GOLD);
        g.drawString("ITEM", 72, y + 100);
        int ix = 72;
        String[] names = {"Bomb Up", "Fire Up", "Speed Up", "Remote", "Heart"};
        PowerUpType[] types = PowerUpType.values();
        for (int i = 0; i < types.length; i++) {
            Graphics2D t = (Graphics2D) g.create();
            t.translate(ix, y + 106);
            Sprites.powerUp(t, 44, types[i], 0, i);
            t.dispose();
            g.setFont(Theme.sans(Font.PLAIN, 13));
            g.setColor(Theme.TEXT);
            g.drawString(names[i], ix + 46, y + 134);
            ix += 140;
        }
        g.setFont(Theme.sans(Font.PLAIN, 14));
        g.setColor(Theme.MUTED);
        g.drawString("Draco hanya rentan 4 detik setelah Fire Breath atau Swoop. Berjalan ke arah bomb = menendangnya.", 72, y + 190);
        g.drawString("Tile berkedip ! = peringatan serangan boss (1 detik).", 72, y + 212);
        g.setFont(Theme.sans(Font.BOLD, 14));
        g.setColor(Theme.alpha(Theme.GOLD, (int) (160 + 90 * Math.sin(time * 4))));
        center(g, "Klik atau tekan tombol apa saja untuk kembali", W / 2.0, H - 48);
    }

    private void keyRow(Graphics2D g, int x, int y, String title, String[] keys, String text, Color accent) {
        if (!title.isEmpty()) {
            g.setFont(Theme.sans(Font.BOLD, 13));
            g.setColor(accent);
            g.drawString(title, x, y - 14);
        }
        int kx = x;
        for (String k : keys) { keycap(g, kx, y - 24, k, accent); kx += 38; }
        g.setFont(Theme.sans(Font.PLAIN, 14));
        g.setColor(Theme.TEXT);
        g.drawString(text, kx + 8, y - 2);
    }

    private void keycap(Graphics2D g, int x, int y, String label, Color accent) {
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new RoundRectangle2D.Double(x, y + 3, 32, 30, 8, 8));
        g.setPaint(new GradientPaint(0, y, Theme.PANEL_LIGHT, 0, y + 30, Theme.PANEL));
        g.fill(new RoundRectangle2D.Double(x, y, 32, 30, 8, 8));
        g.setColor(Theme.alpha(accent, 160));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new RoundRectangle2D.Double(x, y, 32, 30, 8, 8));
        g.setFont(Theme.sans(Font.BOLD, 15));
        g.setColor(Theme.TEXT);
        center(g, label, x + 16, y + 21);
    }

    private void legend(Graphics2D g, int x, double y, nangor.core.BombType type, String text) {
        Graphics2D t = (Graphics2D) g.create();
        t.translate(x - 4, y - 8);
        Sprites.bomb(t, 40, type, 0.2, false, 0);
        t.dispose();
        g.setFont(Theme.sans(Font.PLAIN, 13));
        g.setColor(Theme.TEXT);
        g.drawString(text, x + 38, (float) (y + 22));
    }

    // ---------------------------------------------------------------- pause dan game over

    private void card(Graphics2D g, double x, double y, double w, double h) {
        g.setColor(new Color(0, 0, 0, 100));
        g.fill(new RoundRectangle2D.Double(x + 4, y + 8, w, h, 26, 26));
        g.setPaint(new GradientPaint(0, (float) y, new Color(0x242E48), 0, (float) (y + h), new Color(0x151B2B)));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 26, 26));
        g.setColor(new Color(255, 255, 255, 40));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new RoundRectangle2D.Double(x, y, w, h, 26, 26));
    }

    private void drawPause(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, W, H);
        card(g, W / 2.0 - 230, 160, 460, 390);
        g.setFont(Theme.sans(Font.BOLD, 44));
        g.setColor(Theme.GOLD);
        center(g, "PAUSED", W / 2.0, 230);
        String[][] items = {{"Resume", "Lanjutkan permainan", "p"}, {"Restart", "Mulai ulang dari awal", "r"}, {"Main Menu", "Kembali ke menu utama", "m"}};
        for (int i = 0; i < items.length; i++) {
            Rectangle2D r = new Rectangle2D.Double(W / 2.0 - 190, 260 + i * 80, 380, 62);
            buttons.add(new Button(r, items[i][0], items[i][1], items[i][2].charAt(0)));
        }
        int active = hover >= 0 ? hover : selected;
        for (int i = 0; i < buttons.size(); i++) drawButton(g, buttons.get(i), i == active);
    }

    private void drawGameOver(Graphics2D g) {
        GameSnapshot s = snap;
        if (s == null) return;
        boolean win = s.state() == GameState.WIN;
        double since = (System.nanoTime() - screenSinceNanos) / 1e9;
        g.setColor(new Color(0, 0, 0, (int) (170 * Math.min(1, since * 2))));
        g.fillRect(0, 0, W, H);
        double cardH = 470 + (s.highScores().isEmpty() ? 0 : 20 + 22 * s.highScores().size());
        double cy = Math.max(30, (H - cardH) / 2);
        card(g, W / 2.0 - 260, cy, 520, cardH);
        g.setFont(Theme.sans(Font.BOLD, 46));
        gradientText(g, win ? "MISI SELESAI!" : "GAME OVER", W / 2.0, cy + 66, win ? Theme.GOLD : Theme.RED, win ? Theme.GREEN : new Color(0x8A1F2B));
        g.setFont(Theme.sans(Font.PLAIN, 15));
        g.setColor(Theme.MUTED);
        center(g, win ? "Semua makhluk anomali berhasil dinetralkan" : "Deeper gagal menyelesaikan penyelidikan", W / 2.0, cy + 92);

        String[] rows = {"Musuh dikalahkan", "Bonus nyawa", "Bonus waktu"};
        int[] vals = {s.killScore(), s.lifeBonus(), s.timeBonus()};
        double y = cy + 140;
        for (int i = 0; i < rows.length; i++) {
            double k = ease(Math.min(1, Math.max(0, (since - 0.3 - i * 0.35) / 0.8)));
            g.setFont(Theme.sans(Font.PLAIN, 18));
            g.setColor(Theme.TEXT);
            g.drawString(rows[i], (float) (W / 2.0 - 200), (float) y);
            String v = String.format("%6d", Math.round(vals[i] * k));
            g.setFont(Theme.mono(Font.BOLD, 20));
            g.drawString(v, (float) (W / 2.0 + 200 - g.getFontMetrics().stringWidth(v)), (float) y);
            y += 34;
        }
        g.setColor(new Color(255, 255, 255, 50));
        g.draw(new java.awt.geom.Line2D.Double(W / 2.0 - 200, y - 14, W / 2.0 + 200, y - 14));
        double kt = ease(Math.min(1, Math.max(0, (since - 1.4) / 0.9)));
        g.setFont(Theme.sans(Font.BOLD, 22));
        g.setColor(Theme.GOLD);
        g.drawString("SKOR AKHIR", (float) (W / 2.0 - 200), (float) (y + 16));
        g.setFont(Theme.mono(Font.BOLD, 34));
        String total = String.format("%d", Math.round(s.score() * kt));
        g.drawString(total, (float) (W / 2.0 + 200 - g.getFontMetrics().stringWidth(total)), (float) (y + 20));
        y += 52;
        if (s.highScoreRank() > 0 && since > 2.2) {
            g.setFont(Theme.sans(Font.BOLD, 18));
            g.setColor(Theme.alpha(Theme.GREEN, (int) (190 + 65 * Math.sin(time * 6))));
            center(g, "★ REKOR BARU! Peringkat #" + s.highScoreRank() + " ★", W / 2.0, y);
            y += 10;
        }
        if (!s.highScores().isEmpty()) {
            y += 22;
            g.setFont(Theme.sans(Font.BOLD, 13));
            g.setColor(Theme.MUTED);
            center(g, "HIGH SCORE", W / 2.0, y);
            g.setFont(Theme.mono(Font.PLAIN, 15));
            for (int i = 0; i < s.highScores().size(); i++) {
                y += 22;
                boolean me = s.highScoreRank() == i + 1;
                g.setColor(me ? Theme.GOLD : Theme.TEXT);
                center(g, (i + 1) + ".  " + String.format("%06d", s.highScores().get(i)), W / 2.0, y);
            }
        }
        double by = cy + cardH - 88;
        buttons.add(new Button(new Rectangle2D.Double(W / 2.0 - 236, by, 224, 56), "Main Lagi", "", 'r'));
        buttons.add(new Button(new Rectangle2D.Double(W / 2.0 + 12, by, 224, 56), "Menu Utama", "", 'm'));
        for (int i = 0; i < buttons.size(); i++) drawButton(g, buttons.get(i), i == hover);
    }

    private static double ease(double t) { return 1 - Math.pow(1 - t, 3); }

    private void drawErrorBanner(Graphics2D g) {
        if (error.isEmpty() || System.currentTimeMillis() > errorUntilMs) return;
        g.setFont(Theme.sans(Font.BOLD, 15));
        int w = Math.min(W - 40, g.getFontMetrics().stringWidth(error) + 44);
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new RoundRectangle2D.Double((W - w) / 2.0 + 2, 14, w, 38, 16, 16));
        g.setColor(new Color(0xB0303A));
        g.fill(new RoundRectangle2D.Double((W - w) / 2.0, 10, w, 38, 16, 16));
        g.setColor(Color.WHITE);
        center(g, error, W / 2.0, 35);
    }

    // ---------------------------------------------------------------- util

    private int hit(MouseEvent e) {
        double lx = (e.getX() - offX) / scale, ly = (e.getY() - offY) / scale;
        for (int i = 0; i < buttons.size(); i++) if (buttons.get(i).area().contains(lx, ly)) return i;
        return -1;
    }

    private static void center(Graphics2D g, String text, double cx, double baseline) {
        g.drawString(text, (float) (cx - g.getFontMetrics().stringWidth(text) / 2.0), (float) baseline);
    }

    private static void gradientText(Graphics2D g, String text, double cx, double baseline, Color top, Color bottom) {
        GlyphVector gv = g.getFont().createGlyphVector(g.getFontRenderContext(), text);
        Rectangle2D b = gv.getVisualBounds();
        double x = cx - b.getWidth() / 2 - b.getX();
        Shape outline = gv.getOutline((float) x, (float) baseline);
        g.setColor(new Color(0, 0, 0, 120));
        g.fill(AffineTransform.getTranslateInstance(3, 5).createTransformedShape(outline));
        g.setPaint(new GradientPaint(0, (float) (baseline - b.getHeight()), top, 0, (float) baseline, bottom));
        g.fill(outline);
        g.setColor(new Color(255, 255, 255, 70));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(outline);
    }

    /** Hanya untuk tes: jumlah partikel aktif. */
    int particleCount() { return particles.count(); }

    Screen screen() { return screen; }
}
