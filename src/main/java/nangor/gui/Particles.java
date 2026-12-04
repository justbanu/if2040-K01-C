package nangor.gui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Percikan, serpihan dan asap; hanya dipakai dari EDT. */
final class Particles {
    private static final int MAX = 400;

    private static final class P {
        double x, y, vx, vy, life, maxLife, size, gravity, drag;
        Color color;
        boolean square, glow;
    }

    private final List<P> list = new ArrayList<>();
    private final Random rnd = new Random(12345);

    int count() { return list.size(); }

    void clear() { list.clear(); }

    void update(double dt) {
        for (Iterator<P> it = list.iterator(); it.hasNext(); ) {
            P p = it.next();
            p.life -= dt;
            if (p.life <= 0) { it.remove(); continue; }
            p.vy += p.gravity * dt;
            double k = Math.max(0, 1 - p.drag * dt);
            p.vx *= k;
            p.vy *= k;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
        }
    }

    void draw(Graphics2D g) {
        for (P p : list) {
            double a = Math.max(0, Math.min(1, p.life / p.maxLife));
            double s = p.size * (0.4 + 0.6 * a);
            if (p.glow) {
                g.setColor(Theme.alpha(p.color, (int) (70 * a)));
                g.fill(new Ellipse2D.Double(p.x - s * 1.6, p.y - s * 1.6, s * 3.2, s * 3.2));
            }
            g.setColor(Theme.alpha(p.color, (int) (255 * a)));
            if (p.square) g.fill(new Rectangle2D.Double(p.x - s / 2, p.y - s / 2, s, s));
            else g.fill(new Ellipse2D.Double(p.x - s / 2, p.y - s / 2, s, s));
        }
    }

    private P add(double x, double y, double speed, double life, double size, Color c) {
        if (list.size() >= MAX) return new P();
        P p = new P();
        double ang = rnd.nextDouble() * Math.PI * 2, sp = speed * (0.35 + rnd.nextDouble() * 0.65);
        p.x = x; p.y = y; p.vx = Math.cos(ang) * sp; p.vy = Math.sin(ang) * sp;
        p.life = p.maxLife = life * (0.7 + rnd.nextDouble() * 0.6);
        p.size = size * (0.7 + rnd.nextDouble() * 0.6);
        p.color = c;
        p.drag = 1.5;
        list.add(p);
        return p;
    }

    void burstFire(double x, double y) {
        for (int i = 0; i < 12; i++) {
            P p = add(x, y, 230, 0.7, 7, rnd.nextBoolean() ? Theme.GOLD : new Color(0xFF7A2F));
            p.glow = true; p.gravity = -40;
        }
        for (int i = 0; i < 4; i++) {
            P p = add(x, y, 60, 1.1, 14, new Color(70, 70, 78, 160));
            p.gravity = -60; p.drag = 2.5;
        }
    }

    void burstChips(double x, double y) {
        for (int i = 0; i < 14; i++) {
            P p = add(x, y, 170, 0.8, 6, i % 2 == 0 ? new Color(0xA8672F) : new Color(0x6E3F1B));
            p.square = true; p.gravity = 520; p.drag = 0.6;
        }
    }

    void burstHit(double x, double y) {
        for (int i = 0; i < 22; i++) { P p = add(x, y, 260, 0.6, 6, Theme.RED); p.glow = true; p.gravity = 300; }
    }

    void burstSparkle(double x, double y, Color c) {
        for (int i = 0; i < 18; i++) { P p = add(x, y, 150, 0.9, 6, i % 3 == 0 ? Color.WHITE : c); p.glow = true; p.gravity = -120; }
    }

    void burstPuff(double x, double y, Color c) {
        for (int i = 0; i < 16; i++) { P p = add(x, y, 120, 0.7, 10, c); p.gravity = 80; }
    }

    void burstStar(double x, double y) {
        for (int i = 0; i < 28; i++) { P p = add(x, y, 340, 0.8, 7, i % 2 == 0 ? Color.WHITE : Theme.GOLD); p.glow = true; p.drag = 2.2; }
    }

}
