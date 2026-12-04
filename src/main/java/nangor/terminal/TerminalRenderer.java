package nangor.terminal;

import java.io.PrintWriter;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import nangor.core.GameSnapshot;
import nangor.core.GameState;
import nangor.runtime.Renderer;

public final class TerminalRenderer implements Renderer {
    /** Informasi di luar snapshot: mode yang dipilih dan papan skor. */
    public record MenuInfo(boolean cooperative, List<Integer> top, String map, boolean sound, boolean pvp) { }

    private final Supplier<MenuInfo> info;
    private final PrintWriter out;
    private final boolean ansi;
    private String previous = "";
    public TerminalRenderer(PrintWriter out, boolean ansi, Supplier<MenuInfo> info) {
        this.out = out; this.ansi = ansi; this.info = info;
    }

    public static String text(GameSnapshot s, MenuInfo info) {
        StringBuilder b = new StringBuilder();
        b.append(String.format("%-48s GREEN GARDEN / MAP A%n", "NANGOR BLAST"));
        if (s.state() == GameState.MENU) {
            b.append("MENU\n\n")
             .append("  1  Start Game\n  2  How to Play\n  3  Exit\n\n")
             .append("  C  Co-op 2 pemain : ").append(info.cooperative() ? "ON" : "OFF").append('\n')
             .append("  V  PvP 2 pemain  : ").append(info.pvp() ? "ON (arena PvP)" : "OFF").append('\n')
             .append("  G  Ganti map      : ").append(info.map()).append('\n')
             .append("  S  Suara          : ").append(info.sound() ? "ON" : "OFF").append("\n\n")
             .append("Skor terbaik: ").append(scores(info.top())).append("\n\n")
             .append("Pesan: ").append(s.message()).append('\n');
        } else if (s.state() == GameState.HELP) {
            b.append("HOW TO PLAY\n\n")
             .append("Kalahkan 5 Normal Enemy dan Draco, lalu capai X dalam 300 detik.\n\n")
             .append("KONTROL\n")
             .append("  WASD / panah  Gerak                 Spasi      Pasang bomb\n")
             .append("  1 Normal      2 / E Pumped          3 Remote (setelah ambil r)\n")
             .append("  Q Detonate    P Pause    Saat jeda: P lanjut, R restart, M menu, Q keluar\n\n")
             .append("  V Perisai (2 dtk; cooldown 12 dtk). Bomb Kick (selalu aktif): gerak ke bomb.\n")
             .append("  Co-op: P2 panah, Enter bomb, J/K/L jenis, / remote, C perisai.\n")
             .append("  Co-op: power-up dibagi ke kedua pemain; pemain boleh bertumpuk.\n")
             .append("  PvP (V di menu): kontrol sama dengan co-op; pemain terakhir yang hidup menang.\n\n")
             .append("BOMB DAN BOSS\n")
             .append("  Normal: 3 dtk. Pumped: 4,5 dtk, jangkauan +2, merusak R.\n")
             .append("  Remote: ambil r, lalu Q untuk meledakkan semua bomb remote.\n")
             .append("  Draco rentan 4 dtk setelah Fire Breath atau Swoop.\n")
             .append("  Ledakan menyakiti Deeper; setelah respawn kebal 1,5 dtk.\n\n")
             .append("LEGENDA MAP\n")
             .append("  P Deeper   p kebal    E Enemy    B Draco    X Exit     . jalan\n")
             .append("  # dinding  D rapuh    R kuat (hanya Pumped)\n")
             .append("  o Normal   O Pumped   @ Remote   * ledakan\n")
             .append("  ! warning  ^ serangan Draco\n")
             .append("  + Bomb Up  f Fire Up  s Speed Up  r Remote  h Heart\n\n")
             .append("Tekan tombol apa pun untuk kembali ke menu.\n");
        } else if (s.player() != null) {
            var p = s.player();
            if ("PVP".equals(s.bossStage())) {
                b.append(String.format("%-9s PVP ARENA%n", s.state()));
            }
            int hp = s.enemies().stream().filter(e -> e.kind().equals("DRACO")).mapToInt(GameSnapshot.EnemyView::health).sum();
            if (!"PVP".equals(s.bossStage())) b.append(String.format("%-9s Draco %d/8 | Fase %d | %s%s%n", s.state(), hp,
                    s.bossPhase(), s.bossStage(), s.vulnerable() ? " | RENTAN" : ""));
            b.append(String.format("Nyawa %d/5  |  %s %d  |  Waktu %03ds%n", p.lives(),
                    s.state() == GameState.WIN || s.state() == GameState.LOSE ? "SKOR AKHIR" : "Skor",
                    s.score(), s.secondsLeft()));
            b.append(String.format("Bomb %-6s %d/%d  |  Api %d  |  Speed %.1fx  |  Remote %s%n",
                    p.selected(), p.occupiedSlots(), p.capacity(), p.range(), p.speed(),
                    p.remote() ? "siap" : "terkunci"));
            if (s.players().size() == 2) {
                var second = s.players().get(1);
                b.append(String.format("P2 Nyawa %d | %s %d/%d | Api %d | Remote %s%n", second.lives(), second.selected(),
                        second.occupiedSlots(), second.capacity(), second.range(), second.remote() ? "siap" : "terkunci"));
                b.append("P2: panah gerak | Enter bomb | J/K/L jenis | / remote | C perisai\n");
            }
            b.append('\n');
            b.append("    ");
            for (int x = 1; x <= 14; x++) b.append(String.format("%02d ", x));
            b.append('\n');
            for (int y = 0; y < s.board().size(); y++) {
                b.append(String.format("%02d  ", y + 1));
                for (char tile : s.board().get(y).toCharArray()) b.append(tile).append("  ");
                b.append('\n');
            }
            b.append('\n');
            if (s.state() == GameState.PAUSED)
                b.append("PAUSED: P lanjut  |  R restart  |  M menu  |  Q keluar\n");
            else if (s.state() == GameState.WIN || s.state() == GameState.LOSE)
                b.append("R restart  |  M menu  |  Q keluar\n");
            else b.append("WASD/panah gerak  |  Spasi pasang  |  1/2/3 bomb  |  Q ledak  |  P pause\n");
            if (s.state() == GameState.WIN || s.state() == GameState.LOSE)
                b.append("Skor terbaik: ").append(scores(info.top())).append('\n');
            b.append("Pesan: ").append(s.message()).append('\n');
        }
        return b.toString();
    }

    private static String scores(List<Integer> top) {
        return top.isEmpty() ? "belum ada" : top.stream().map(String::valueOf).collect(Collectors.joining(", "));
    }

    @Override public void render(GameSnapshot snapshot) {
        String frame = text(snapshot, info.get());
        if (frame.equals(previous)) return;
        if (ansi) {
            out.print("\033[H");
            for (String line : frame.split("\n", -1)) out.print(line + "\033[K\r\n");
            out.print("\033[J");
        } else { out.println(frame); }
        out.flush(); previous = frame;
    }
}
