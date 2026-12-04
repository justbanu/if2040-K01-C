package nangor.core.event;

import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Observer yang mencatat kejadian; nama thread ditambahkan oleh konfigurasi logger. */
public final class EventLogger implements Consumer<GameEvent> {
    private static final Logger LOG = LoggerFactory.getLogger(EventLogger.class);

    @Override
    public void accept(GameEvent event) {
        LOG.debug("{}", event);
    }
}
