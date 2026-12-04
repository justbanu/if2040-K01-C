package nangor.gui;

import java.awt.Graphics2D;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

public final class GameAssets {
    static final List<String> NAMES = List.of("menu-background", "logo", "floor", "wall", "destructible", "reinforced",
            "player1", "player2", "enemy", "draco", "bomb-normal", "bomb-pumped", "bomb-remote", "exit",
            "explosion-center", "explosion-horizontal", "explosion-vertical", "warning", "attack", "shield",
            "powerup-bomb", "powerup-fire", "powerup-speed", "powerup-remote", "powerup-heart",
            "intro-background", "intro-button", "menu-settings-panel", "menu-button-hover", "checkbox-off", "checkbox-on");
    private static final Map<String, BufferedImage> IMAGES = new HashMap<>();
    private static final Map<String, ImageIcon> ICONS = new HashMap<>();
    private static Font pixelFont;
    private GameAssets() { }

    public static void preload() throws IOException {
        try { for (String name : NAMES) image(name); font(28f); }
        catch (UncheckedIOException e) { throw e.getCause(); }
    }

    static synchronized Font font(float size) {
        if (pixelFont == null) {
            String path = "/assets/font/PixelifySans-Regular.ttf";
            try (var stream = GameAssets.class.getResourceAsStream(path)) {
                if (stream == null) throw new IOException("Font tidak ditemukan: " + path);
                pixelFont = Font.createFont(Font.TRUETYPE_FONT, stream);
            } catch (IOException | FontFormatException e) {
                throw new UncheckedIOException(new IOException("Gagal memuat font " + path + ": " + e.getMessage(), e));
            }
        }
        return pixelFont.deriveFont(size);
    }

    static synchronized BufferedImage image(String name) {
        return IMAGES.computeIfAbsent(name, key -> {
            String path = "/assets/" + key + ".png";
            try (var stream = GameAssets.class.getResourceAsStream(path)) {
                if (stream == null) throw new IOException("Aset tidak ditemukan: " + path);
                BufferedImage source = ImageIO.read(stream);
                if (source == null) throw new IOException("PNG tidak valid: " + path);
                if (source.getColorModel().hasAlpha()) source = trim(source);
                int limit = key.endsWith("-background") ? 1920
                        : key.equals("logo") || key.equals("intro-button") || key.startsWith("menu-") ? 1000 : 256;
                double scale = Math.min(1, limit / (double) Math.max(source.getWidth(), source.getHeight()));
                return resize(source, Math.max(1, (int) (source.getWidth() * scale)), Math.max(1, (int) (source.getHeight() * scale)));
            } catch (IOException e) { throw new UncheckedIOException("Gagal memuat " + path + ": " + e.getMessage(), e); }
        });
    }

    private static BufferedImage trim(BufferedImage source) {
        int left = source.getWidth(), top = source.getHeight(), right = -1, bottom = -1;
        for (int y = 0; y < source.getHeight(); y++) for (int x = 0; x < source.getWidth(); x++)
            if ((source.getRGB(x, y) >>> 24) > 16) {
                left = Math.min(left, x); right = Math.max(right, x); top = Math.min(top, y); bottom = Math.max(bottom, y);
            }
        if (right < left) throw new IllegalArgumentException("Aset seluruhnya transparan");
        return source.getSubimage(left, top, right - left + 1, bottom - top + 1);
    }

    private static BufferedImage resize(BufferedImage source, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(source, 0, 0, width, height, null);
        } finally { g.dispose(); }
        return result;
    }

    static void draw(Graphics2D g, String name, int x, int y, int width, int height) {
        BufferedImage image = image(name);
        double scale = Math.min(width / (double) image.getWidth(), height / (double) image.getHeight());
        int w = Math.max(1, (int) (image.getWidth() * scale)), h = Math.max(1, (int) (image.getHeight() * scale));
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(image, x + (width - w) / 2, y + (height - h) / 2, w, h, null);
    }

    static synchronized ImageIcon icon(String name, int width, int height) {
        return ICONS.computeIfAbsent(name + ":" + width + ":" + height, key -> {
            BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            try { draw(g, name, 0, 0, width, height); }
            finally { g.dispose(); }
            ImageIcon icon = new ImageIcon(canvas); icon.setDescription(name); return icon;
        });
    }

    static synchronized ImageIcon tileIcon(char tile, int size) {
        return ICONS.computeIfAbsent("tile:" + tile + ":" + size, key -> {
            BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = canvas.createGraphics();
            try {
                draw(g, "floor", 0, 0, size, size);
                if (tile != '.') draw(g, tile(tile), 0, 0, size, size);
            } finally { g.dispose(); }
            return new ImageIcon(canvas, SwingRenderer.tileName(tile));
        });
    }

    static String tile(char tile) {
        return switch (tile) {
            case '.' -> "floor"; case '#' -> "wall"; case 'D' -> "destructible"; case 'R' -> "reinforced";
            case 'P', 'p' -> "player1"; case '2' -> "player2"; case 'E' -> "enemy"; case 'B' -> "draco";
            case 'X' -> "exit"; case '+' -> "powerup-bomb"; case 'f' -> "powerup-fire"; case 's' -> "powerup-speed";
            case 'r' -> "powerup-remote"; case 'h' -> "powerup-heart"; case 'o' -> "bomb-normal";
            case 'O' -> "bomb-pumped"; case '@' -> "bomb-remote"; case '!' -> "warning"; case '^' -> "attack";
            case '*' -> "explosion-center"; default -> throw new IllegalArgumentException("Tile tidak dikenal: " + tile);
        };
    }
}
