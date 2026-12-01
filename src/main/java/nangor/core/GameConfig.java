package nangor.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Pengaturan permainan; dapat dibaca dari config/settings.properties dan diubah lewat argumen CLI. */
public final class GameConfig {
    private Path mapPath = Path.of("config", "green_garden.map");
    private Path customMapPath = Path.of("config", "custom.map");
    private Path highScorePath = Path.of("config", "highscores.txt");
    private boolean bombKick = true;
    private double timerSeconds = 300.0;
    private long seed = 0L; // 0 = acak

    public static GameConfig defaults() { return new GameConfig(); }

    /** Nilai yang salah ketik diabaikan (tetap default); file belum ada = semua default. */
    public static GameConfig load(Path file) {
        GameConfig c = new GameConfig();
        if (!Files.isRegularFile(file)) return c;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException e) {
            return c;
        }
        c.mapPath = Path.of(p.getProperty("map", c.mapPath.toString()));
        c.customMapPath = Path.of(p.getProperty("customMap", c.customMapPath.toString()));
        c.highScorePath = Path.of(p.getProperty("highScores", c.highScorePath.toString()));
        c.bombKick = Boolean.parseBoolean(p.getProperty("bombKick", "true"));
        try { c.timerSeconds = Math.max(1, Double.parseDouble(p.getProperty("timer", "300"))); } catch (NumberFormatException ignored) { }
        try { c.seed = Long.parseLong(p.getProperty("seed", "0")); } catch (NumberFormatException ignored) { }
        return c;
    }

    public Path mapPath() { return mapPath; }
    public Path customMapPath() { return customMapPath; }
    public Path highScorePath() { return highScorePath; }
    public boolean bombKick() { return bombKick; }
    public double timerSeconds() { return timerSeconds; }
    public long seed() { return seed; }
    public GameConfig mapPath(Path p) { this.mapPath = p; return this; }
    public GameConfig customMapPath(Path p) { this.customMapPath = p; return this; }
    public GameConfig bombKick(boolean b) { this.bombKick = b; return this; }
    public GameConfig timerSeconds(double t) { this.timerSeconds = t; return this; }
    public GameConfig seed(long s) { this.seed = s; return this; }
}
