package nangor.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Bus event generik. Listener yang melempar exception tidak mengganggu listener lain. */
public final class EventBus<E> {
    private static final Logger log = LoggerFactory.getLogger(EventBus.class);
    private final List<Consumer<? super E>> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(Consumer<? super E> listener) { listeners.add(listener); }

    public void publish(E event) {
        for (Consumer<? super E> l : listeners) {
            try {
                l.accept(event);
            } catch (RuntimeException ex) {
                log.warn("Listener gagal untuk event {}", event, ex);
            }
        }
    }
}
