package nangor.core;

import java.nio.file.Path;
import java.util.List;

/** Salinan papan skor di memori yang aman dibaca banyak thread (renderer) dan diperbarui sesudah skor disimpan. */
public final class ScoreBoard {
    private final Path file;
    private volatile List<Integer> top;

    public ScoreBoard(Path file) {
        this.file = file;
        this.top = List.copyOf(HighScoreStore.load(file));
    }

    public List<Integer> top() { return top; }

    /** Menyimpan skor (disk I/O) lalu memperbarui salinan. @return peringkat 1..5 atau 0 bila tidak masuk. */
    public int record(int score) {
        int rank = HighScoreStore.add(file, score);
        top = List.copyOf(HighScoreStore.load(file));
        return rank;
    }
}
