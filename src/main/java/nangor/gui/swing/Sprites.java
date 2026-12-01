package nangor.ui.swing;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import nangor.core.BombType;
import nangor.core.Direction;
import nangor.core.PowerUpType;

/**
 * Semua gambar dibuat secara prosedural (tanpa file gambar) supaya proyek tetap satu paket kode. Setiap method
 * menggambar pada kotak berukuran {@code s} piksel yang sudah di-translate ke posisi (0,0).
 */
public final class Sprites {
    private Sprites() { }

    public static void shadow(Graphics2D g, double s, double scale) {
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(s * (0.5 - 0.3 * scale), s * 0.72, s * 0.6 * scale, s * 0.16 * scale));
    }

    // ---------------------------------------------------------------- tanah

    public static void floor(Graphics2D g, double s, int tx, int ty) {
        boolean alt = (tx + ty) % 2 == 0;
        g.setPaint(new GradientPaint(0, 0, alt ? new Color(0x2F6B3F) : new Color(0x2A6038), 0, (float) s, alt ? new Color(0x285C37) : new Color(0x245432)));
        g.fill(new java.awt.geom.Rectangle2D.Double(0, 0, s, s));
        int h = (tx * 73856093) ^ (ty * 19349663);
        g.setColor(new Color(255, 255, 255, 14));
        g.fill(new Ellipse2D.Double(s * 0.1 + (h & 7) * s * 0.07, s * 0.12 + ((h >> 3) & 7) * s * 0.07, s * 0.22, s * 0.14));
        if ((h & 3) == 0) { // rumput kecil
            g.setColor(new Color(0x4FA45E));
            g.setStroke(new BasicStroke((float) (s * 0.035), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double bx = s * (0.2 + ((h >> 4) & 7) * 0.08), by = s * 0.82;
            g.draw(new java.awt.geom.Line2D.Double(bx, by, bx - s * 0.04, by - s * 0.14));
            g.draw(new java.awt.geom.Line2D.Double(bx, by, bx + s * 0.02, by - s * 0.17));
            g.draw(new java.awt.geom.Line2D.Double(bx, by, bx + s * 0.07, by - s * 0.12));
        }
        g.setColor(new Color(0, 0, 0, 22));
        g.draw(new java.awt.geom.Rectangle2D.Double(0.5, 0.5, s - 1, s - 1));
    }

    public static void wall(Graphics2D g, double s, int tx, int ty) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x8A91A3), 0, (float) s, new Color(0x4F5568)));
        g.fill(new RoundRectangle2D.Double(1, 1, s - 2, s - 2, s * 0.14, s * 0.14));
        g.setColor(new Color(255, 255, 255, 60));
        g.fill(new RoundRectangle2D.Double(3, 3, s - 6, s * 0.2, s * 0.1, s * 0.1));
        g.setColor(new Color(0, 0, 0, 70));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(new java.awt.geom.Line2D.Double(s * 0.1, s * 0.5, s * 0.9, s * 0.5));
        g.draw(new java.awt.geom.Line2D.Double(s * ((tx + ty) % 2 == 0 ? 0.35 : 0.65), s * 0.5, s * ((tx + ty) % 2 == 0 ? 0.35 : 0.65), s * 0.9));
        g.draw(new java.awt.geom.Line2D.Double(s * ((tx + ty) % 2 == 0 ? 0.65 : 0.35), s * 0.1, s * ((tx + ty) % 2 == 0 ? 0.65 : 0.35), s * 0.5));
        int h = (tx * 83492791) ^ (ty * 29); // lumut acak tapi tetap untuk tile yang sama
        if ((h & 1) == 0) {
            g.setColor(new Color(0x4C9A57));
            g.fill(new Ellipse2D.Double(s * 0.08, s * 0.06, s * 0.34, s * 0.14));
            g.fill(new Ellipse2D.Double(s * 0.22, s * 0.1, s * 0.2, s * 0.14));
        }
        g.setColor(new Color(0, 0, 0, 90));
        g.setStroke(new BasicStroke(1.2f));
        g.draw(new RoundRectangle2D.Double(1, 1, s - 2, s - 2, s * 0.14, s * 0.14));
    }

    public static void crate(Graphics2D g, double s) {
        RoundRectangle2D body = new RoundRectangle2D.Double(2, 2, s - 4, s - 4, s * 0.1, s * 0.1);
        g.setPaint(new GradientPaint(0, 0, new Color(0xC98B4B), 0, (float) s, new Color(0x8F5A2B)));
        g.fill(body);
        g.setColor(new Color(0x6B3E1A));
        g.setStroke(new BasicStroke((float) (s * 0.05)));
        g.draw(body);
        for (int i = 1; i < 4; i++) g.draw(new java.awt.geom.Line2D.Double(4, s * i / 4.0, s - 4, s * i / 4.0));
        g.setColor(new Color(255, 255, 255, 40));
        g.fill(new RoundRectangle2D.Double(4, 4, s - 8, s * 0.12, 4, 4));
        g.setColor(new Color(0x3B3B3B));
        for (double[] n : new double[][] {{0.14, 0.14}, {0.86, 0.14}, {0.14, 0.86}, {0.86, 0.86}}) g.fill(new Ellipse2D.Double(s * n[0] - 2, s * n[1] - 2, 4, 4));
    }

    public static void reinforced(Graphics2D g, double s, double t) {
        RoundRectangle2D body = new RoundRectangle2D.Double(2, 2, s - 4, s - 4, s * 0.16, s * 0.16);
        g.setPaint(new GradientPaint(0, 0, new Color(0x6C86B5), 0, (float) s, new Color(0x384A6E)));
        g.fill(body);
        g.setColor(new Color(0x1F2B44));
        g.setStroke(new BasicStroke((float) (s * 0.05)));
        g.draw(body);
        double glow = 0.6 + 0.4 * Math.sin(t * 2.2);
        g.setColor(new Color(120, 220, 255, (int) (110 + 120 * glow)));
        g.setStroke(new BasicStroke((float) (s * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D rune = new Path2D.Double();
        rune.moveTo(s * 0.3, s * 0.3); rune.lineTo(s * 0.7, s * 0.3); rune.lineTo(s * 0.5, s * 0.7); rune.closePath();
        g.draw(rune);
        g.draw(new java.awt.geom.Line2D.Double(s * 0.5, s * 0.3, s * 0.5, s * 0.82));
        g.setColor(new Color(255, 255, 255, 50));
        g.fill(new RoundRectangle2D.Double(4, 4, s - 8, s * 0.12, 4, 4));
    }

    public static void exit(Graphics2D g, double s, double t, boolean open) {
        Color c = open ? Theme.GREEN : new Color(0x9B4B4B);
        double pulse = open ? 0.85 + 0.15 * Math.sin(t * 4) : 0.7;
        g.setPaint(new RadialGradientPaint(new Point2D.Double(s / 2, s / 2), (float) (s * 0.6), new float[] {0f, 1f},
                new Color[] {Theme.alpha(c, (int) (230 * pulse)), Theme.alpha(c, 0)}));
        g.fill(new Ellipse2D.Double(-s * 0.1, -s * 0.1, s * 1.2, s * 1.2));
        g.setStroke(new BasicStroke((float) (s * 0.08), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(open ? new Color(0xD5FFE2) : new Color(0xD9A0A0));
        for (int i = 0; i < 3; i++) {
            double r = s * (0.18 + 0.1 * i), ang = t * (open ? 2.2 : 0.4) * (i % 2 == 0 ? 1 : -1);
            g.draw(new Arc2D.Double(s / 2 - r, s / 2 - r, 2 * r, 2 * r, Math.toDegrees(ang), 250, Arc2D.OPEN));
        }
        if (!open) { // gembok sederhana
            g.setColor(new Color(0x4A2020));
            g.fill(new RoundRectangle2D.Double(s * 0.38, s * 0.46, s * 0.24, s * 0.2, 4, 4));
            g.setStroke(new BasicStroke((float) (s * 0.04)));
            g.draw(new Arc2D.Double(s * 0.4, s * 0.3, s * 0.2, s * 0.24, 0, 180, Arc2D.OPEN));
        }
    }

    // ---------------------------------------------------------------- karakter

    public static void player(Graphics2D g, double s, int index, Direction facing, double t, boolean moving) {
        Color base = index == 0 ? new Color(0x4DA3FF) : new Color(0x34D8B8);
        Color dark = index == 0 ? new Color(0x2561B5) : new Color(0x1B8F7B);
        double bob = moving ? Math.sin(t * 16) * s * 0.03 : Math.sin(t * 3) * s * 0.012;
        g.translate(0, bob);
        shadow(g, s, 1);
        g.setPaint(new GradientPaint(0, (float) (s * 0.4), base, 0, (float) (s * 0.78), dark));
        g.fill(new RoundRectangle2D.Double(s * 0.27, s * 0.42, s * 0.46, s * 0.38, s * 0.2, s * 0.2));
        g.setColor(dark.darker());
        g.fill(new Ellipse2D.Double(s * 0.24, s * 0.74, s * 0.2, s * 0.1));
        g.fill(new Ellipse2D.Double(s * 0.56, s * 0.74, s * 0.2, s * 0.1));
        g.setColor(new Color(0xFFDFB8));
        g.fill(new Ellipse2D.Double(s * 0.3, s * 0.14, s * 0.4, s * 0.38));
        g.setColor(Theme.GOLD); // helm
        g.fill(new Arc2D.Double(s * 0.28, s * 0.1, s * 0.44, s * 0.36, 0, 180, Arc2D.CHORD));
        g.fill(new RoundRectangle2D.Double(s * 0.25, s * 0.27, s * 0.5, s * 0.05, 3, 3));
        g.setColor(Theme.GOLD_DARK);
        g.fill(new RoundRectangle2D.Double(s * 0.46, s * 0.07, s * 0.08, s * 0.1, 3, 3));
        double ex = facing == Direction.LEFT ? -0.05 : facing == Direction.RIGHT ? 0.05 : 0;
        double ey = facing == Direction.UP ? -0.03 : facing == Direction.DOWN ? 0.03 : 0;
        if (facing != Direction.UP) {
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(s * (0.36 + ex * 0.4), s * 0.33, s * 0.12, s * 0.12));
            g.fill(new Ellipse2D.Double(s * (0.52 + ex * 0.4), s * 0.33, s * 0.12, s * 0.12));
            g.setColor(new Color(0x1A1A2A));
            g.fill(new Ellipse2D.Double(s * (0.395 + ex), s * (0.365 + ey), s * 0.06, s * 0.07));
            g.fill(new Ellipse2D.Double(s * (0.555 + ex), s * (0.365 + ey), s * 0.06, s * 0.07));
        }
        g.translate(0, -bob);
    }

    public static void slime(Graphics2D g, double s, boolean chaser, boolean chasing, double t, int seed) {
        double squash = 0.06 * Math.sin(t * 5 + seed);
        Color a = chaser ? new Color(0xFF8A3D) : new Color(0xE0505A);
        Color b = chaser ? new Color(0xC2480F) : new Color(0x93222C);
        if (chasing) {
            double p = 0.5 + 0.5 * Math.sin(t * 12);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(s / 2, s / 2), (float) (s * 0.55), new float[] {0f, 1f},
                    new Color[] {new Color(255, 60, 40, (int) (90 + 90 * p)), new Color(255, 60, 40, 0)}));
            g.fill(new Ellipse2D.Double(-s * 0.1, -s * 0.1, s * 1.2, s * 1.2));
        }
        shadow(g, s, 1.1);
        double w = s * (0.62 + squash), h = s * (0.52 - squash);
        g.setPaint(new GradientPaint(0, (float) (s * 0.3), a, 0, (float) (s * 0.8), b));
        g.fill(new Ellipse2D.Double(s / 2 - w / 2, s * 0.8 - h, w, h));
        g.setColor(new Color(255, 255, 255, 80));
        g.fill(new Ellipse2D.Double(s * 0.3, s * 0.34, s * 0.16, s * 0.1));
        if (chaser) { // duri kecil
            g.setColor(b.darker());
            for (int i = 0; i < 3; i++) {
                Path2D sp = new Path2D.Double();
                double x0 = s * (0.32 + i * 0.18);
                sp.moveTo(x0, s * 0.34); sp.lineTo(x0 + s * 0.05, s * 0.2); sp.lineTo(x0 + s * 0.1, s * 0.34); sp.closePath();
                g.fill(sp);
            }
        }
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(s * 0.34, s * 0.5, s * 0.13, s * 0.15));
        g.fill(new Ellipse2D.Double(s * 0.53, s * 0.5, s * 0.13, s * 0.15));
        g.setColor(chasing ? new Color(0xB00000) : new Color(0x1A1A2A));
        g.fill(new Ellipse2D.Double(s * 0.385, s * 0.555, s * 0.06, s * 0.08));
        g.fill(new Ellipse2D.Double(s * 0.555, s * 0.555, s * 0.06, s * 0.08));
        if (chasing || chaser) { // alis marah
            g.setColor(new Color(0x2A0A0A));
            g.setStroke(new BasicStroke((float) (s * 0.04), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new java.awt.geom.Line2D.Double(s * 0.32, s * 0.46, s * 0.46, s * 0.51));
            g.draw(new java.awt.geom.Line2D.Double(s * 0.68, s * 0.46, s * 0.54, s * 0.51));
        }
    }

    /** Draco digambar sedikit lebih besar dari satu tile. */
    public static void dragon(Graphics2D g, double s, Direction facing, boolean vulnerable, int phase, boolean warning, double t) {
        Color body = phase == 2 ? new Color(0xB5413A) : new Color(0x3FA35A);
        Color belly = phase == 2 ? new Color(0xF0B38A) : new Color(0xD8E58B);
        Color dark = body.darker().darker();
        double flap = Math.sin(t * (warning ? 14 : 6));
        double sc = 1.35, cx = s / 2, cy = s / 2 + s * 0.04;
        g.translate(cx, cy);
        g.scale(sc, sc);
        g.translate(-cx, -cy);
        if (warning || vulnerable) {
            Color aura = vulnerable ? new Color(255, 255, 160) : new Color(255, 70, 50);
            double p = 0.5 + 0.5 * Math.sin(t * 10);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) (s * 0.65), new float[] {0f, 1f},
                    new Color[] {Theme.alpha(aura, (int) (90 + 100 * p)), Theme.alpha(aura, 0)}));
            g.fill(new Ellipse2D.Double(cx - s * 0.7, cy - s * 0.7, s * 1.4, s * 1.4));
        }
        shadow(g, s, 1.3);
        g.setColor(dark); // sayap
        for (int side = -1; side <= 1; side += 2) {
            Path2D w = new Path2D.Double();
            double bx = cx + side * s * 0.14, by = cy - s * 0.04;
            w.moveTo(bx, by);
            w.lineTo(bx + side * s * (0.42 + 0.05 * flap), by - s * (0.34 + 0.08 * flap));
            w.lineTo(bx + side * s * 0.36, by + s * 0.05);
            w.lineTo(bx + side * s * 0.2, by + s * 0.24);
            w.closePath();
            g.fill(w);
        }
        g.setPaint(new GradientPaint(0, (float) (s * 0.25), body, 0, (float) (s * 0.85), dark));
        g.fill(new Ellipse2D.Double(s * 0.22, s * 0.28, s * 0.56, s * 0.56));
        g.setColor(belly);
        g.fill(new Ellipse2D.Double(s * 0.34, s * 0.45, s * 0.32, s * 0.34));
        g.setColor(dark); // duri punggung
        for (int i = 0; i < 4; i++) {
            Path2D sp = new Path2D.Double();
            double x0 = s * (0.3 + i * 0.13);
            sp.moveTo(x0, s * 0.3); sp.lineTo(x0 + s * 0.05, s * 0.18); sp.lineTo(x0 + s * 0.1, s * 0.3); sp.closePath();
            g.fill(sp);
        }
        // kepala + moncong menghadap pemain
        double hx = cx + facing.dx * s * 0.2, hy = cy - s * 0.02 + facing.dy * s * 0.2;
        g.setPaint(new GradientPaint(0, (float) (hy - s * 0.2), body.brighter(), 0, (float) (hy + s * 0.2), body));
        g.fill(new Ellipse2D.Double(hx - s * 0.22, hy - s * 0.2, s * 0.44, s * 0.4));
        g.setColor(belly);
        g.fill(new Ellipse2D.Double(hx + facing.dx * s * 0.08 - s * 0.14, hy + facing.dy * s * 0.08 - s * 0.09 + s * 0.04, s * 0.28, s * 0.18));
        g.setColor(new Color(0xF2E7C9)); // tanduk
        for (int side = -1; side <= 1; side += 2) {
            Path2D h = new Path2D.Double();
            h.moveTo(hx + side * s * 0.1, hy - s * 0.16);
            h.lineTo(hx + side * s * 0.2, hy - s * 0.34);
            h.lineTo(hx + side * s * 0.02, hy - s * 0.2);
            h.closePath();
            g.fill(h);
        }
        g.setColor(phase == 2 ? new Color(0xFFE23D) : new Color(0xFFF3A0));
        g.fill(new Ellipse2D.Double(hx - s * 0.15, hy - s * 0.1, s * 0.1, s * 0.1));
        g.fill(new Ellipse2D.Double(hx + s * 0.05, hy - s * 0.1, s * 0.1, s * 0.1));
        g.setColor(new Color(0x2A0A0A));
        g.fill(new Ellipse2D.Double(hx - s * 0.12, hy - s * 0.085, s * 0.04, s * 0.07));
        g.fill(new Ellipse2D.Double(hx + s * 0.08, hy - s * 0.085, s * 0.04, s * 0.07));
        if (vulnerable) { // bintang pusing
            g.setColor(Theme.GOLD);
            for (int i = 0; i < 3; i++) {
                double a = t * 4 + i * Math.PI * 2 / 3;
                star(g, cx + Math.cos(a) * s * 0.3, hy - s * 0.32 + Math.sin(a) * s * 0.06, s * 0.06);
            }
        }
        g.translate(cx, cy);
        g.scale(1 / sc, 1 / sc);
        g.translate(-cx, -cy);
    }

    public static void star(Graphics2D g, double cx, double cy, double r) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double rr = i % 2 == 0 ? r : r * 0.45, a = -Math.PI / 2 + i * Math.PI / 5;
            double x = cx + Math.cos(a) * rr, y = cy + Math.sin(a) * rr;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.closePath();
        g.fill(p);
    }

    // ---------------------------------------------------------------- bomb, ledakan, item

    public static void bomb(Graphics2D g, double s, BombType type, double fuse, boolean sliding, double t) {
        double pulse = 1 + 0.07 * Math.sin(t * (6 + 14 * fuse));
        double r = s * (type == BombType.PUMPED ? 0.4 : 0.34) * pulse;
        double cx = s / 2, cy = s * 0.58;
        shadow(g, s, 1);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx - r * 0.35, cy - r * 0.4), (float) (r * 1.5), new float[] {0f, 1f},
                new Color[] {type == BombType.REMOTE ? new Color(0x7E8AA3) : new Color(0x4A4F5C), new Color(0x0D0F14)}));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        g.setColor(new Color(255, 255, 255, 90));
        g.fill(new Ellipse2D.Double(cx - r * 0.55, cy - r * 0.7, r * 0.4, r * 0.28));
        if (type == BombType.PUMPED) {
            g.setColor(new Color(0xFF5A3C));
            g.setStroke(new BasicStroke((float) (s * 0.05)));
            g.draw(new Arc2D.Double(cx - r * 0.8, cy - r * 0.8, r * 1.6, r * 1.6, 200, 140, Arc2D.OPEN));
        }
        if (type == BombType.REMOTE) {
            g.setColor(new Color(0xB0B8CC));
            g.setStroke(new BasicStroke((float) (s * 0.04), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new java.awt.geom.Line2D.Double(cx + r * 0.3, cy - r * 0.8, cx + r * 0.6, cy - r * 1.4));
            boolean on = (int) (t * 4) % 2 == 0;
            g.setColor(on ? new Color(0xFF4040) : new Color(0x702020));
            g.fill(new Ellipse2D.Double(cx + r * 0.5, cy - r * 1.5, s * 0.08, s * 0.08));
        } else { // sumbu + percikan
            g.setColor(new Color(0xC9A36B));
            g.setStroke(new BasicStroke((float) (s * 0.035), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double fx = cx + r * 0.5, fy = cy - r * 1.35;
            Path2D fuseP = new Path2D.Double();
            fuseP.moveTo(cx + r * 0.1, cy - r * 0.9);
            fuseP.quadTo(cx + r * 0.35, cy - r * 1.3, fx, fy);
            g.draw(fuseP);
            double fl = 0.6 + 0.4 * Math.sin(t * 30);
            g.setColor(new Color(255, (int) (190 + 60 * fl), 60, 230));
            g.fill(new Ellipse2D.Double(fx - s * 0.05 * (1 + fl), fy - s * 0.05 * (1 + fl), s * 0.1 * (1 + fl), s * 0.1 * (1 + fl)));
            g.setColor(new Color(255, 255, 255, 220));
            g.fill(new Ellipse2D.Double(fx - s * 0.02, fy - s * 0.02, s * 0.04, s * 0.04));
        }
        if (sliding) {
            g.setColor(new Color(255, 255, 255, 60));
            g.setStroke(new BasicStroke(2f));
            for (int i = 0; i < 3; i++) g.draw(new java.awt.geom.Line2D.Double(s * 0.05, s * (0.4 + i * 0.12), s * 0.3, s * (0.4 + i * 0.12)));
        }
    }

    /** Satu tile ledakan; {@code progress} 0..1 (baru meledak -> hampir habis). */
    public static void explosionTile(Graphics2D g, double s, double progress, double t, int seed) {
        double a = Math.max(0, 1 - progress * progress);
        double flick = 0.9 + 0.1 * Math.sin(t * 40 + seed);
        double r = s * 0.62 * flick * (0.85 + 0.15 * (1 - progress));
        g.setPaint(new RadialGradientPaint(new Point2D.Double(s / 2, s / 2), (float) r, new float[] {0f, 0.35f, 0.7f, 1f},
                new Color[] {new Color(255, 255, 230, (int) (255 * a)), new Color(255, 214, 80, (int) (240 * a)),
                        new Color(255, 120, 30, (int) (200 * a)), new Color(200, 40, 10, 0)}));
        g.fill(new Ellipse2D.Double(s / 2 - r, s / 2 - r, 2 * r, 2 * r));
    }

    public static void warning(Graphics2D g, double s, double t) {
        double p = 0.5 + 0.5 * Math.sin(t * 10);
        g.setColor(new Color(255, 200, 40, (int) (50 + 70 * p)));
        g.fill(new java.awt.geom.Rectangle2D.Double(1, 1, s - 2, s - 2));
        g.setColor(new Color(255, 70, 40, (int) (120 + 110 * p)));
        g.setStroke(new BasicStroke(3f));
        g.draw(new java.awt.geom.Rectangle2D.Double(3, 3, s - 6, s - 6));
        g.setFont(Theme.sans(java.awt.Font.BOLD, (float) (s * 0.5)));
        g.setColor(new Color(255, 240, 120, (int) (170 + 85 * p)));
        java.awt.FontMetrics fm = g.getFontMetrics();
        g.drawString("!", (float) (s / 2 - fm.stringWidth("!") / 2.0), (float) (s / 2 + fm.getAscent() * 0.35));
    }

    public static void attackFlame(Graphics2D g, double s, double t, int seed) {
        double f = 0.85 + 0.15 * Math.sin(t * 35 + seed * 1.7);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(s / 2, s / 2), (float) (s * 0.62), new float[] {0f, 0.5f, 1f},
                new Color[] {new Color(255, 245, 160, 240), new Color(255, 90, 30, (int) (230 * f)), new Color(160, 20, 20, 0)}));
        g.fill(new Ellipse2D.Double(-s * 0.1, -s * 0.1, s * 1.2, s * 1.2));
    }

    public static Color powerUpColor(PowerUpType type) {
        return switch (type) {
            case BOMB_UP -> new Color(0x4DA3FF);
            case FIRE_UP -> new Color(0xFF8A3D);
            case SPEED_UP -> new Color(0x4CD97B);
            case REMOTE -> new Color(0xB36BFF);
            case HEART -> new Color(0xFF5C8A);
        };
    }

    public static void powerUp(Graphics2D g, double s, PowerUpType type, double t, int seed) {
        double bob = Math.sin(t * 3.5 + seed) * s * 0.04;
        Color c = powerUpColor(type);
        g.translate(0, bob);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(s / 2, s / 2), (float) (s * 0.55), new float[] {0f, 1f},
                new Color[] {Theme.alpha(c, 150), Theme.alpha(c, 0)}));
        g.fill(new Ellipse2D.Double(-s * 0.05, -s * 0.05, s * 1.1, s * 1.1));
        g.setPaint(new GradientPaint(0, (float) (s * 0.2), c.brighter(), 0, (float) (s * 0.8), c.darker()));
        g.fill(new RoundRectangle2D.Double(s * 0.18, s * 0.18, s * 0.64, s * 0.64, s * 0.28, s * 0.28));
        g.setColor(new Color(255, 255, 255, 120));
        g.fill(new RoundRectangle2D.Double(s * 0.26, s * 0.22, s * 0.48, s * 0.14, s * 0.1, s * 0.1));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke((float) (s * 0.055), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (type) {
            case BOMB_UP -> {
                g.fill(new Ellipse2D.Double(s * 0.34, s * 0.42, s * 0.3, s * 0.3));
                g.draw(new java.awt.geom.Line2D.Double(s * 0.62, s * 0.34, s * 0.7, s * 0.26));
            }
            case FIRE_UP -> {
                Path2D f = new Path2D.Double();
                f.moveTo(s * 0.5, s * 0.24); f.curveTo(s * 0.7, s * 0.42, s * 0.72, s * 0.7, s * 0.5, s * 0.74);
                f.curveTo(s * 0.28, s * 0.7, s * 0.3, s * 0.48, s * 0.5, s * 0.24);
                g.fill(f);
            }
            case SPEED_UP -> {
                for (int i = 0; i < 2; i++) {
                    Path2D ch = new Path2D.Double();
                    double x = s * (0.36 + i * 0.16);
                    ch.moveTo(x, s * 0.32); ch.lineTo(x + s * 0.14, s * 0.5); ch.lineTo(x, s * 0.68);
                    g.draw(ch);
                }
            }
            case REMOTE -> {
                g.draw(new java.awt.geom.Line2D.Double(s * 0.5, s * 0.72, s * 0.5, s * 0.42));
                g.fill(new Ellipse2D.Double(s * 0.45, s * 0.34, s * 0.1, s * 0.1));
                g.draw(new Arc2D.Double(s * 0.32, s * 0.26, s * 0.36, s * 0.36, 40, 100, Arc2D.OPEN));
                g.draw(new Arc2D.Double(s * 0.24, s * 0.18, s * 0.52, s * 0.52, 45, 90, Arc2D.OPEN));
            }
            case HEART -> heart(g, s * 0.5, s * 0.52, s * 0.3, Color.WHITE);
        }
        g.translate(0, -bob);
    }

    public static void heart(Graphics2D g, double cx, double cy, double size, Color c) {
        Path2D h = new Path2D.Double();
        h.moveTo(cx, cy + size * 0.45);
        h.curveTo(cx - size * 0.9, cy - size * 0.05, cx - size * 0.45, cy - size * 0.75, cx, cy - size * 0.25);
        h.curveTo(cx + size * 0.45, cy - size * 0.75, cx + size * 0.9, cy - size * 0.05, cx, cy + size * 0.45);
        h.closePath();
        g.setColor(c);
        g.fill(h);
    }

    public static void miniBomb(Graphics2D g, double x, double y, double r, boolean filled, Color color) {
        g.setColor(filled ? color : new Color(255, 255, 255, 40));
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        g.setColor(new Color(255, 255, 255, filled ? 120 : 30));
        g.fill(new Ellipse2D.Double(x - r * 0.5, y - r * 0.6, r * 0.5, r * 0.35));
    }

    public static void clearComposite(Graphics2D g) { g.setComposite(AlphaComposite.SrcOver); }
}
