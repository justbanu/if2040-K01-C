package nangor.core.event;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Observer generik. Listener yang melempar exception tidak mengganggu listener lain. */
public final class EventBus<E> {
    private static final Logger LOG = LoggerFactory.getLogger(EventBus.class);

    private final List<Consumer<? super E>> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(Consumer<? super E> listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    public void publish(E event) {
        for (Consumer<? super E> listener : listeners) {
            try {
                listener.accept(event);
            } catch (RuntimeException e) {
                LOG.warn("Listener gagal untuk event {}", event, e);
            }
        }
    }
}
