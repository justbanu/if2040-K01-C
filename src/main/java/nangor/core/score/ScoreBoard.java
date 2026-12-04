package nangor.core.score;

import java.nio.file.Path;
import java.util.List;

/** Salinan papan skor di memori yang aman dibaca renderer dan diperbarui sesudah skor disimpan. */
public final class ScoreBoard {
    private final Path file;
    private volatile List<Integer> top;

    public ScoreBoard(Path file) {
        this.file = file;
        this.top = HighScoreStore.load(file);
    }

    public List<Integer> top() { return top; }

    /** Disk I/O: jangan dipanggil sambil memegang lock engine. */
    public int record(int score) {
        int rank = HighScoreStore.add(file, score);
        top = HighScoreStore.load(file);
        return rank;
    }
}
