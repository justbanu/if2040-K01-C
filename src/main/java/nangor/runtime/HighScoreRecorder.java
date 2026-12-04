package nangor.runtime;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import nangor.core.event.GameEvent;
import nangor.core.score.ScoreBoard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Observer high score. Penulisan disk berjalan di thread score-io, di luar lock engine. */
public final class HighScoreRecorder implements Consumer<GameEvent>, AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(HighScoreRecorder.class);

    private final ScoreBoard board;
    private final ExecutorService io = Executors.newSingleThreadExecutor(task -> new Thread(task, "score-io"));

    public HighScoreRecorder(Path file) {
        board = new ScoreBoard(file);
    }

    @Override
    public void accept(GameEvent event) {
        // Skor PvP tidak dicatat sebagai high score kampanye.
        if (event instanceof GameEvent.GameEnded ended && !ended.pvp() && !io.isShutdown()) {
            io.execute(() -> board.record(ended.score()));
        }
    }

    public List<Integer> top() {
        return board.top();
    }

    /** Menunggu penyimpanan yang masih berjalan. */
    @Override
    public void close() {
        io.shutdown();
        try {
            if (!io.awaitTermination(2, TimeUnit.SECONDS)) {
                LOG.warn("High score belum selesai disimpan");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
