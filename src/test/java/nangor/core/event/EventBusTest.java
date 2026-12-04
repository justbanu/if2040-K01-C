package nangor.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class EventBusTest {
    @Test
    void failingListenerDoesNotBlockOthers() {
        EventBus<String> bus = new EventBus<>();
        List<String> seen = new ArrayList<>();
        bus.subscribe(s -> { throw new IllegalStateException("sengaja"); });
        bus.subscribe(seen::add);
        bus.publish("a");
        assertEquals(List.of("a"), seen);
    }
}
