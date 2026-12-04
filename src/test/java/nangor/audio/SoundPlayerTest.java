package nangor.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import nangor.core.GameState;
import nangor.core.event.GameEvent;
import nangor.core.map.Position;
import org.junit.jupiter.api.Test;

class SoundPlayerTest {
    @Test
    void everyEffectIsAudiblePcm() {
        for (SoundEffect effect : SoundEffect.values()) {
            byte[] pcm = effect.pcm();
            assertEquals(0, pcm.length % 2);
            boolean audible = false;
            for (byte b : pcm) {
                audible |= b != 0;
            }
            assertTrue(audible, effect.name());
        }
        assertEquals(SoundEffect.WIN, SoundPlayer.effectFor(new GameEvent.GameEnded(GameState.WIN, 1, false)));
        assertEquals(SoundEffect.LOSE, SoundPlayer.effectFor(new GameEvent.GameEnded(GameState.LOSE, 1, false)));
    }

    @Test
    void playsOnAudioThreadAndRespectsMute() throws Exception {
        BlockingQueue<String> played = new LinkedBlockingQueue<>();
        try (SoundPlayer player = new SoundPlayer(pcm -> played.add(Thread.currentThread().getName()), true)) {
            player.accept(new GameEvent.BombKicked(new Position(1, 1)));
            assertEquals("audio", played.poll(2, TimeUnit.SECONDS));
            assertFalse(player.toggle());
            player.accept(new GameEvent.BombKicked(new Position(1, 1)));
            assertNull(played.poll(100, TimeUnit.MILLISECONDS));
            assertTrue(player.toggle());
            player.accept(new GameEvent.BombKicked(new Position(1, 1)));
            assertNotNull(played.poll(2, TimeUnit.SECONDS));
        }
    }

    @Test
    void brokenDeviceDisablesSoundWithoutCrashing() throws Exception {
        try (SoundPlayer player = new SoundPlayer(pcm -> {
            throw new IllegalStateException("tidak ada kartu suara");
        }, true)) {
            player.accept(new GameEvent.BombKicked(new Position(1, 1)));
            for (int i = 0; i < 200 && player.enabled(); i++) {
                Thread.sleep(10);
            }
            assertFalse(player.enabled());
            player.accept(new GameEvent.BombKicked(new Position(1, 1)));
        }
    }
}
