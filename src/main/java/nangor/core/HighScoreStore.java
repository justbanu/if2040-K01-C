package nangor.core;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Lima skor tertinggi, satu angka per baris. Aman dipanggil dari beberapa thread; penyimpanan lewat file
 * sementara lalu dipindah sehingga file tidak rusak bila program mati saat menulis.
 */
public final class HighScoreStore {
    public static final Path DEFAULT_FILE = Path.of("config", "highscores.txt");
    public static final int MAX = 5;

    private static final System.Logger LOG = System.getLogger(HighScoreStore.class.getName());
    private static final Object LOCK = new Object();

    private HighScoreStore() {}

    public static List<Integer> load() { return load(DEFAULT_FILE); }

    /** Terurut dari terbesar, maksimal {@link #MAX}. File belum ada = kosong; baris rusak dilewati. */
    public static List<Integer> load(Path file) {
        synchronized (LOCK) {
            List<Integer> scores = new ArrayList<>();
            try {
                for (String s : Files.readAllLines(file)) {
                    try { scores.add(Integer.parseInt(s.trim())); } catch (NumberFormatException ignored) { }
                }
            } catch (IOException ignored) { }
            scores.sort(Comparator.reverseOrder());
            return new ArrayList<>(scores.subList(0, Math.min(MAX, scores.size())));
        }
    }

    /** true bila skor ini akan masuk papan (skor 0 tidak dihitung). */
    public static boolean qualifies(Path file, int score) {
        if (score <= 0) return false;
        List<Integer> top = load(file);
        return top.size() < MAX || score > top.get(top.size() - 1);
    }

    public static void add(int score) { add(DEFAULT_FILE, score); }

    /** @return peringkat (1..MAX) bila masuk papan, atau 0. */
    public static int add(Path file, int score) {
        if (score <= 0) return 0; // skor nol tidak layak masuk papan
        synchronized (LOCK) {
            List<Integer> scores = load(file);
            scores.add(score);
            scores.sort(Comparator.reverseOrder());
            List<Integer> kept = scores.subList(0, Math.min(MAX, scores.size()));
            try {
                Path dir = file.toAbsolutePath().getParent();
                if (dir != null) Files.createDirectories(dir);
                Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
                Files.write(tmp, kept.stream().map(String::valueOf).toList());
                try {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                LOG.log(System.Logger.Level.WARNING, "Gagal menyimpan high score: " + e.getMessage());
            }
            int idx = kept.indexOf(score);
            return score > 0 && idx >= 0 ? idx + 1 : 0;
        }
    }
}
