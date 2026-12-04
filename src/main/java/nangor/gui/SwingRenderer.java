package nangor.gui;

import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.swing.Icon;
import javax.swing.JPanel;
import nangor.core.bomb.BombType;
import nangor.core.map.Direction;
import nangor.core.GameSnapshot;
import nangor.core.GameState;
import nangor.core.map.Position;
import nangor.core.map.PowerUpType;
import nangor.runtime.Renderer;

@SuppressWarnings("serial")
public final class SwingRenderer extends JPanel implements Renderer {
    private static final int TILE = 56;
    private GameSnapshot snapshot;
    private final Map<String, Point2D.Double> shown = new HashMap<>();
    private final Map<String, Position> targets = new HashMap<>();
    private final Map<String, Direction> facing = new HashMap<>();
    private final Map<Position, Double> flameStarted = new HashMap<>();
    private final Particles particles = new Particles();
    private double time, shake, hitFlash;
    private long lastNanos;
    private BufferedImage terrainCache;
    private List<String> cachedTerrain;
    private final List<Position> animatedTerrain = new ArrayList<>();

    public SwingRenderer() {
        setPreferredSize(new Dimension(784, 560)); setMinimumSize(new Dimension(420, 300));
        setBackground(Theme.BG); setFocusable(true);
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent event) { requestFocusInWindow(); }
        });
        addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent event) { repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent event) { repaint(); }
        });
        getAccessibleContext().setAccessibleName("Arena Green Garden");
    }

    void resetAnimation() {
        snapshot = null; shown.clear(); targets.clear(); facing.clear(); flameStarted.clear();
        particles.clear(); time = 0; shake = 0; hitFlash = 0; lastNanos = 0;
        terrainCache = null; cachedTerrain = null; animatedTerrain.clear();
    }

    @Override public void render(GameSnapshot next) {
        if (next.equals(snapshot)) return;
        if (snapshot != null && next.elapsedMillis() < snapshot.elapsedMillis()) resetAnimation();
        if (snapshot != null && next.state() == GameState.PLAYING) effects(snapshot, next);
        boolean boardChanged = snapshot == null || !snapshot.board().equals(next.board());
        snapshot = next;
        Set<String> alive = new HashSet<>();
        for (int i = 0; i < next.players().size(); i++) if (next.players().get(i).lives() > 0)
            target("p" + i, next.players().get(i).position(), alive);
        for (var enemy : next.enemies()) target("e" + enemy.id(), enemy.position(), alive);
        for (var bomb : next.bombs()) if (bomb.armed()) target("b" + bomb.id(), bomb.position(), alive);
        shown.keySet().retainAll(alive); targets.keySet().retainAll(alive); facing.keySet().retainAll(alive);
        flameStarted.keySet().retainAll(next.explosions());
        for (Position p : next.explosions()) flameStarted.putIfAbsent(p, time);
        if (boardChanged) getAccessibleContext().setAccessibleDescription(String.join("\n", next.board()));
        repaint();
    }

    private void target(String key, Position p, Set<String> alive) {
        alive.add(key); Position old = targets.put(key, p);
        if (old != null && !old.equals(p)) {
            int dx = p.x() - old.x(), dy = p.y() - old.y();
            facing.put(key, Math.abs(dx) >= Math.abs(dy) ? (dx > 0 ? Direction.RIGHT : Direction.LEFT)
                    : (dy > 0 ? Direction.DOWN : Direction.UP));
            // Respawns and teleports must not animate through walls.
            if (Math.abs(dx) + Math.abs(dy) > 1) shown.put(key, new Point2D.Double(p.x(), p.y()));
        }
        shown.putIfAbsent(key, new Point2D.Double(p.x(), p.y()));
    }

    void advance(long now) {
        double dt = lastNanos == 0 ? 0 : Math.min(0.05, Math.max(0, (now - lastNanos) / 1e9)); lastNanos = now;
        if (snapshot == null || snapshot.state() != GameState.PLAYING) return;
        time += dt; double k = 1 - Math.exp(-dt * 20);
        for (var entry : shown.entrySet()) {
            Position target = targets.get(entry.getKey()); Point2D.Double p = entry.getValue();
            p.x += (target.x() - p.x) * k; p.y += (target.y() - p.y) * k;
        }
        particles.update(dt); shake = Math.max(0, shake - dt * 14); hitFlash = Math.max(0, hitFlash - dt * 2.2); repaint();
    }

    private void effects(GameSnapshot old, GameSnapshot next) {
        for (var bomb : next.bombs()) if (!bomb.armed() && next.explosions().contains(bomb.position())
                && old.bombs().stream().noneMatch(previous -> previous.id() == bomb.id() && !previous.armed())) {
            Position p = bomb.position();
            particles.burstFire((p.x() + 0.5) * TILE, (p.y() + 0.5) * TILE); shake = Math.max(shake, 3);
        }
        for (int i = 0; i < Math.min(old.players().size(), next.players().size()); i++) {
            var p = next.players().get(i); var previous = old.players().get(i);
            if (p.lives() < previous.lives()) {
                particles.burstHit((p.position().x() + 0.5) * TILE, (p.position().y() + 0.5) * TILE);
                hitFlash = 1; shake = 6; shown.put("p" + i, new Point2D.Double(p.position().x(), p.position().y()));
            }
        }
        for (var enemy : old.enemies()) {
            var current = next.enemies().stream().filter(e -> e.id() == enemy.id()).findFirst();
            if (current.isEmpty()) particles.burstPuff((enemy.position().x() + 0.5) * TILE, (enemy.position().y() + 0.5) * TILE, Theme.RED);
            else if (current.get().health() < enemy.health()) particles.burstStar((enemy.position().x() + 0.5) * TILE, (enemy.position().y() + 0.5) * TILE);
        }
        for (int y = 0; y < next.terrain().size(); y++) for (int x = 0; x < 14; x++) {
            char before = old.terrain().get(y).charAt(x), after = next.terrain().get(y).charAt(x);
            double px = (x + 0.5) * TILE, py = (y + 0.5) * TILE;
            if ((before == 'D' || before == 'R') && after != before) particles.burstChips(px, py);
            if ("+fsrh".indexOf(before) >= 0 && after != before) particles.burstSparkle(px, py, Theme.GOLD);
        }
    }

    private void cacheTerrain(int width, int height) {
        if (terrainCache != null && terrainCache.getWidth() == width && terrainCache.getHeight() == height
                && snapshot.terrain().equals(cachedTerrain)) return;
        terrainCache = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        cachedTerrain = snapshot.terrain(); animatedTerrain.clear();
        Graphics2D g = terrainCache.createGraphics();
        try {
            g.scale(width / (14.0 * TILE), height / (10.0 * TILE));
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int y = 0; y < 10; y++) for (int x = 0; x < 14; x++) {
                char kind = cachedTerrain.get(y).charAt(x); Graphics2D local = at(g, x, y);
                try {
                    Sprites.floor(local, TILE, x, y);
                    if (kind == '#' || kind == 'D') tile(local, kind, TILE, x, y, 0, false);
                    else if (kind != '.') animatedTerrain.add(new Position(x, y));
                } finally { local.dispose(); }
            }
        } finally { g.dispose(); }
    }

    public static String tileName(char tile) {
        return switch (tile) {
            case '#' -> "Dinding"; case '.' -> "Jalan"; case 'D' -> "Block rapuh"; case 'R' -> "Block reinforced";
            case 'P', 'p' -> "Pemain 1"; case '2' -> "Pemain 2"; case 'E' -> "Enemy"; case 'B' -> "Draco";
            case 'X' -> "Exit"; case '+' -> "Bomb Up"; case 'f' -> "Fire Up"; case 's' -> "Speed Up";
            case 'r' -> "Remote"; case 'h' -> "Heart"; case 'o' -> "Normal Bomb"; case 'O' -> "Pumped Bomb";
            case '@' -> "Remote Bomb"; case '*' -> "Ledakan"; case '!' -> "Peringatan"; case '^' -> "Serangan";
            default -> "Tile";
        };
    }

    static void tile(Graphics2D g, char tile, double size, int x, int y, double time, boolean exitOpen) {
        switch (tile) {
            case '.' -> Sprites.floor(g, size, x, y);
            case '#' -> Sprites.wall(g, size, x, y);
            case 'D' -> Sprites.crate(g, size);
            case 'R' -> Sprites.reinforced(g, size, time);
            case 'X' -> Sprites.exit(g, size, time, exitOpen);
            case 'E' -> Sprites.slime(g, size, false, false, time, 0);
            case 'B' -> Sprites.dragon(g, size, Direction.DOWN, false, 1, false, time);
            case 'P', '2' -> Sprites.player(g, size, tile == 'P' ? 0 : 1, Direction.DOWN, time, false);
            case 'o', 'O', '@' -> Sprites.bomb(g, size, tile == 'o' ? BombType.NORMAL : tile == 'O' ? BombType.PUMPED : BombType.REMOTE, 0, false, time);
            case '!' -> Sprites.warning(g, size, time);
            case '^' -> Sprites.attackFlame(g, size, time, x + y);
            case '*' -> Sprites.explosionTile(g, size, 0, time, x + y);
            default -> {
                for (PowerUpType power : PowerUpType.values()) if (power.symbol == tile) Sprites.powerUp(g, size, power, time, x + y);
            }
        }
    }

    static Icon icon(char tile, int size) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(java.awt.Component c, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                try { g.translate(x, y); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    tile(g, tile, size, 0, 0, 0, false); }
                finally { g.dispose(); }
            }
        };
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (snapshot == null || snapshot.terrain().isEmpty()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double scale = Math.min(getWidth() / (14.0 * TILE), getHeight() / (10.0 * TILE));
            if (scale <= 0) return;
            cacheTerrain(Math.max(1, (int) Math.ceil(14 * TILE * scale * Math.abs(g.getTransform().getScaleX()))),
                    Math.max(1, (int) Math.ceil(10 * TILE * scale * Math.abs(g.getTransform().getScaleY()))));
            g.translate((getWidth() - 14 * TILE * scale) / 2, (getHeight() - 10 * TILE * scale) / 2); g.scale(scale, scale);
            g.clipRect(0, 0, 14 * TILE, 10 * TILE); g.translate(Math.sin(time * 71) * shake, Math.cos(time * 59) * shake);
            g.drawImage(terrainCache, 0, 0, 14 * TILE, 10 * TILE, null);
            for (Position p : animatedTerrain) {
                Graphics2D local = at(g, p.x(), p.y());
                try { tile(local, snapshot.terrain().get(p.y()).charAt(p.x()), TILE, p.x(), p.y(), time, snapshot.enemies().isEmpty()); }
                finally { local.dispose(); }
            }
            for (Position p : snapshot.warning()) drawTile(g, '!', p);
            for (Position p : snapshot.attack()) drawTile(g, '^', p);
            for (Position p : snapshot.explosions()) {
                Graphics2D local = at(g, p.x(), p.y());
                try { Sprites.explosionTile(local, TILE, Math.min(0.9, (time - flameStarted.get(p)) / 0.5), time, p.hashCode()); }
                finally { local.dispose(); }
            }
            for (var bomb : snapshot.bombs()) if (bomb.armed()) {
                Point2D.Double p = shown.get("b" + bomb.id()); Graphics2D local = at(g, p.x, p.y);
                try { Sprites.bomb(local, TILE, bomb.type(), 0, bomb.sliding(), time); } finally { local.dispose(); }
            }
            for (var enemy : snapshot.enemies()) {
                String key = "e" + enemy.id(); Point2D.Double p = shown.get(key); Graphics2D local = at(g, p.x, p.y);
                try {
                    if (enemy.kind().equals("DRACO")) Sprites.dragon(local, TILE, facing.getOrDefault(key, Direction.DOWN), snapshot.vulnerable(), snapshot.bossPhase(), !snapshot.warning().isEmpty(), time);
                    else Sprites.slime(local, TILE, enemy.behavior().equals("CHASE"), enemy.behavior().equals("CHASE"), time, (int) enemy.id());
                } finally { local.dispose(); }
            }
            for (int i = 0; i < snapshot.players().size(); i++) {
                var player = snapshot.players().get(i); if (player.lives() <= 0) continue;
                String key = "p" + i; Point2D.Double p = shown.get(key); Graphics2D local = at(g, p.x, p.y);
                try {
                    boolean moving = Math.abs(p.x - player.position().x()) + Math.abs(p.y - player.position().y()) > 0.04;
                    Sprites.player(local, TILE, i, facing.getOrDefault(key, Direction.DOWN), time, moving);
                    if (player.invulnerable()) { local.setColor(Theme.CYAN); local.setStroke(new BasicStroke(2)); local.drawOval(4, 2, TILE - 8, TILE - 4); }
                    local.setFont(GameAssets.font(16f)); local.setColor(Theme.BG); local.fillRoundRect(0, 0, 19, 18, 4, 4);
                    local.setColor(Theme.TEXT); local.drawString("" + (i + 1), 5, 14);
                } finally { local.dispose(); }
            }
            particles.draw(g);
            if (hitFlash > 0) { g.setColor(Theme.alpha(Theme.RED, (int) (hitFlash * 55))); g.fillRect(0, 0, 14 * TILE, 10 * TILE); }
        } finally { g.dispose(); }
        if (hasFocus()) { graphics.setColor(Theme.TEXT); graphics.drawRect(1, 1, getWidth() - 3, getHeight() - 3); }
    }

    private static Graphics2D at(Graphics2D g, double x, double y) {
        Graphics2D local = (Graphics2D) g.create(); local.translate(x * TILE, y * TILE); return local;
    }
    private void drawTile(Graphics2D g, char kind, Position p) {
        Graphics2D local = at(g, p.x(), p.y());
        try { tile(local, kind, TILE, p.x(), p.y(), time, false); } finally { local.dispose(); }
    }
}
