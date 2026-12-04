package nangor.core.score;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Lima skor tertinggi, satu angka per baris. Aman dipanggil dari beberapa thread; penyimpanan lewat file
 * sementara lalu dipindah sehingga file tidak rusak bila program mati saat menulis.
 */
public final class HighScoreStore {
    public static final int MAX = 5;
    private static final Logger LOG = LoggerFactory.getLogger(HighScoreStore.class);
    private static final Object LOCK = new Object();

    private HighScoreStore() { }

    /** Terurut dari terbesar. File belum ada berarti kosong; baris rusak dilewati. */
    public static List<Integer> load(Path file) {
        synchronized (LOCK) {
            List<Integer> scores = new ArrayList<>();
            try {
                for (String line : Files.readAllLines(file)) {
                    try {
                        scores.add(Integer.parseInt(line.trim()));
                    } catch (NumberFormatException e) {
                        LOG.warn("Baris high score dilewati: {}", line);
                    }
                }
            } catch (NoSuchFileException e) {
                LOG.debug("Belum ada file high score: {}", file);
            } catch (IOException e) {
                LOG.warn("Gagal membaca high score", e);
            }
            return top(scores);
        }
    }

    /** @return peringkat 1..MAX bila masuk papan, atau 0 */
    public static int add(Path file, int score) {
        if (score <= 0) {
            return 0;
        }
        synchronized (LOCK) {
            List<Integer> scores = new ArrayList<>(load(file));
            scores.add(score);
            List<Integer> kept = top(scores);
            try {
                save(file, kept);
            } catch (IOException e) {
                LOG.warn("Gagal menyimpan high score", e);
                return 0;
            }
            return kept.indexOf(score) + 1;
        }
    }

    private static List<Integer> top(List<Integer> scores) {
        return scores.stream().sorted(Comparator.reverseOrder()).limit(MAX).toList();
    }

    private static void save(Path file, List<Integer> scores) throws IOException {
        Path target = file.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), ".score-", ".tmp");
        try {
            Files.write(temporary, scores.stream().map(String::valueOf).toList());
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
