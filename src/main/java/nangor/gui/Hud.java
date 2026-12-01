package nangor.ui;

import java.util.ArrayList;
import java.util.List;
import nangor.core.GameSnapshot;
import nangor.core.GameSnapshot.PlayerView;
import nangor.core.GameState;
import nangor.core.MenuOption;

/** Teks HUD, bantuan, dan layar akhir. Dipakai bersama oleh renderer terminal dan tes. */
public final class Hud {
    private Hud() { }

    public static String formatTime(int seconds) { return String.format("%02d:%02d", seconds / 60, seconds % 60); }

    public static String bar(int value, int max, int width) {
        if (max <= 0) return "-".repeat(width);
        int filled = Math.max(0, Math.min(width, (int) Math.round((double) value / max * width)));
        return "#".repeat(filled) + "-".repeat(width - filled);
    }

    public static String header(GameSnapshot s) {
        return String.format("%s  |  SCORE %06d  |  TIME %s  |  MUSUH %d", s.stationName(), s.score(), formatTime(s.timeLeft()), s.enemiesLeft());
    }

    public static String playerLine(GameSnapshot s, PlayerView p) {
        String tag = s.coop() ? "P" + (p.index() + 1) + " " : "";
        String lives = p.lives() > 0 ? "*".repeat(p.lives()) : "MATI";
        return String.format("%sNYAWA %-5s BOMB %d/%d RANGE %d SPD %d%% [%s] REMOTE %s%s", tag, lives,
                p.bombCapacity() - p.activeBombs(), p.bombCapacity(), p.range(), p.speedPercent(),
                p.selected().name(), p.remoteUnlocked() ? "siap" : "terkunci", p.invulnerable() ? " (kebal)" : "");
    }

    public static String bossLine(GameSnapshot s) {
        GameSnapshot.BossView b = s.boss();
        if (b == null) return "";
        if (b.health() <= 0) return b.name().toUpperCase() + " DIKALAHKAN";
        String extra = b.vulnerable() ? "  << RENTAN! SERANG SEKARANG >>" : (b.attack().isEmpty() ? "" : "  !! " + b.attack().toUpperCase());
        return String.format("%s [%s] %d/%d  FASE %d%s", b.name().toUpperCase(), bar(b.health(), b.maxHealth(), 16),
                b.health(), b.maxHealth(), b.phase(), extra);
    }

    public static List<String> lines(GameSnapshot s) {
        List<String> out = new ArrayList<>();
        out.add(header(s));
        for (PlayerView p : s.players()) out.add(playerLine(s, p));
        String boss = bossLine(s);
        if (!boss.isEmpty()) out.add(boss);
        out.add(s.message() == null ? "" : ">> " + s.message());
        return out;
    }

    public static List<String> gameOverLines(GameSnapshot s) {
        boolean win = s.state() == GameState.WIN;
        List<String> out = new ArrayList<>();
        out.add(win ? "*** MISI SELESAI ***" : "*** GAME OVER ***");
        out.add(win ? "Semua makhluk anomali berhasil dinetralkan!" : "Deeper gagal menyelesaikan penyelidikan...");
        out.add("");
        out.add(String.format("Musuh dikalahkan : %6d", s.killScore()));
        out.add(String.format("Bonus nyawa      : %6d", s.lifeBonus()));
        out.add(String.format("Bonus waktu      : %6d", s.timeBonus()));
        out.add(String.format("SKOR AKHIR       : %6d", s.score()));
        if (s.highScoreRank() > 0) out.add("REKOR BARU! Peringkat #" + s.highScoreRank());
        if (!s.highScores().isEmpty()) {
            out.add("");
            out.add("-- High Score --");
            for (int i = 0; i < s.highScores().size(); i++) out.add((i + 1) + ". " + String.format("%06d", s.highScores().get(i)));
        }
        out.add("");
        out.add("R : main lagi    M : menu utama    Q : keluar");
        return out;
    }

    public static List<String> menuLines() {
        List<String> out = new ArrayList<>();
        for (MenuOption o : MenuOption.values()) out.add((o.ordinal() + 1) + ". " + o.label());
        return out;
    }

    public static List<String> howToPlayLines() {
        List<String> out = new ArrayList<>();
        out.add("=== HOW TO PLAY ===");
        out.add("Tujuan: kalahkan 5 Normal Enemy dan boss Draco, lalu capai pintu keluar (X) sebelum 5 menit habis.");
        out.add("Ledakan bombmu sendiri juga melukaimu. Nyawa awal 3, maksimum 5.");
        out.add("");
        out.add("PLAYER 1   W A S D / panah : gerak     B / Spasi : pasang bomb     Q : detonate remote");
        out.add("           1 Normal  2 / E Pumped  3 Remote (butuh item r)         P / Esc : pause");
        out.add("PLAYER 2   (co-op) I J K L : gerak      Enter / U : bomb    7 8 9 / Y O H : jenis bomb   M : detonate");
        out.add("");
        out.add("Bomb: Normal 3 dtk | Pumped 4,5 dtk, +2 jangkauan, memecah blok R, 2 damage ke boss | Remote meledak saat Q");
        out.add("Draco hanya rentan 4 detik setelah Fire Breath atau Swoop. Berjalan ke arah bomb = menendangnya.");
        out.add("Item: + Bomb Up   f Fire Up   s Speed Up   r Remote   h Heart");
        out.add("Simbol: # tembok   D blok   R blok baja   X pintu   ! peringatan   ^ serangan boss   * ledakan");
        out.add("");
        out.add("Tekan tombol apa saja untuk kembali.");
        return out;
    }
}
