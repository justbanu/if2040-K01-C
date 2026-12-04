package nangor.core;

import static nangor.core.Rig.at;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import nangor.core.enemy.NormalEnemy;
import nangor.core.event.GameEvent;
import nangor.core.map.Direction;
import org.junit.jupiter.api.Test;

/** F05 (normal enemy), F08, F09, dan thread-safety fasad. */
class GameFlowTest {
    @Test
    void menuRejectsInvalidInput() {
        Rig r = new Rig();
        r.send(GameCommand.Action.PAUSE);
        assertEquals(GameState.MENU, r.game.state());
        assertTrue(r.view().message().contains("tidak valid"));
        r.send(GameCommand.Action.HELP);
        r.send(GameCommand.Action.START);
        assertEquals(GameState.HELP, r.game.state());
        r.send(GameCommand.Action.BACK);
        r.send(GameCommand.Action.START);
        assertEquals(GameState.PLAYING, r.game.state());
        r.send(GameCommand.Action.EXIT);
        assertEquals(GameState.EXIT, r.game.state());
    }

    @Test
    void chaseWithinThreeTilesElsePatrol() {
        Rig r = Rig.playing();
        NormalEnemy chaser = (NormalEnemy) r.enemy(0);
        r.player().moveTo(at(7, 2));
        r.advance(700);
        assertEquals("CHASE", chaser.behavior());
        assertEquals(at(8, 3), chaser.position());
        r.player().moveTo(at(1, 1));
        r.advance(700);
        assertEquals("PATROL", chaser.behavior());
    }

    @Test
    void winNeedsAllEnemiesDefeatedAndBonusIsGivenOnce() {
        Rig r = Rig.playing();
        r.player().moveTo(r.world().map().exit());
        r.advance(10);
        assertEquals(GameState.PLAYING, r.game.state());
        r.killEnemies();
        r.advance(990);
        assertEquals(GameState.WIN, r.game.state());
        assertEquals(3 * 100 + 299 * 10, r.view().score());
        r.advance(3000);
        r.place();
        assertEquals(3290, r.view().score());
    }

    @Test
    void timeoutLosesWithoutBonusEvenOnExit() {
        Rig r = Rig.isolated();
        r.world().advance(299_990);
        r.player().moveTo(r.world().map().exit());
        r.advance(10);
        assertEquals(GameState.LOSE, r.game.state());
        assertEquals(0, r.view().score());
    }

    @Test
    void pauseFreezesEverything() {
        Rig r = Rig.playing();
        r.place();
        r.advance(500);
        r.send(GameCommand.Action.PAUSE);
        GameSnapshot before = r.view();
        r.advance(60_000);
        r.move(Direction.DOWN);
        assertEquals(before.board(), r.view().board());
        assertEquals(before.elapsedMillis(), r.view().elapsedMillis());
        assertEquals(before.bombs(), r.view().bombs());
    }

    @Test
    void restartRestoresInitialWorld() {
        Rig r = Rig.playing();
        GameSnapshot original = r.view();
        r.move(Direction.RIGHT);
        r.place();
        r.advance(1000);
        r.send(GameCommand.Action.PAUSE);
        r.send(GameCommand.Action.RESTART);
        GameSnapshot reset = r.view();
        assertEquals(original.board(), reset.board());
        assertEquals(original.player(), reset.player());
        assertEquals(original.enemies(), reset.enemies());
        assertEquals(0, reset.score());
        assertEquals(0, reset.elapsedMillis());
    }

    @Test
    void eventsAreObservable() {
        Rig r = new Rig();
        List<GameEvent> seen = new ArrayList<>();
        r.game.events().subscribe(seen::add);
        r.send(GameCommand.Action.START);
        r.place();
        r.advance(300_000);
        assertTrue(seen.stream().anyMatch(e -> e instanceof GameEvent.BombPlaced));
        assertEquals(1, seen.stream().filter(e -> e instanceof GameEvent.GameEnded).count());
    }

    @Test
    void engineIsSafeToUseFromSeveralThreads() throws InterruptedException {
        Rig r = Rig.playing();
        List<Throwable> failures = new java.util.concurrent.CopyOnWriteArrayList<>();
        Thread input = new Thread(() -> {
            for (int i = 0; i < 2000; i++) {
                r.move(i % 2 == 0 ? Direction.RIGHT : Direction.LEFT);
                r.place();
            }
        }, "input-test");
        Thread renderer = new Thread(() -> {
            for (int i = 0; i < 2000; i++) {
                r.view();
            }
        }, "render-test");
        input.setUncaughtExceptionHandler((t, e) -> failures.add(e));
        renderer.setUncaughtExceptionHandler((t, e) -> failures.add(e));
        input.start();
        renderer.start();
        for (int i = 0; i < 500; i++) {
            r.advance(10);
        }
        input.join(10_000);
        renderer.join(10_000);
        assertFalse(input.isAlive() || renderer.isAlive());
        assertEquals(List.of(), failures);
        assertThrows(UnsupportedOperationException.class, () -> r.view().board().add("x"));
    }
}
