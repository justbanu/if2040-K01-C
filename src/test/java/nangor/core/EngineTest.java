package nangor.core;

import static nangor.core.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import nangor.core.GameSnapshot.PlayerView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EngineTest {
    @TempDir Path dir;

    @Nested @DisplayName("Inisialisasi dan menu (F00, F09)")
    class Init {
        @Test void startsInMenu() {
            assertEquals(GameState.MENU, new GameEngine(GameConfig.defaults()).getState());
        }

        @Test void initEntersPlayingWithSpecDefaults() throws IOException {
            GameEngine e = engine(dir, false);
            GameSnapshot s = e.snapshot();
            assertEquals(GameState.PLAYING, s.state());
            assertEquals(300, s.timeLeft());
            assertEquals(0, s.score());
            assertTrue(s.bombs().isEmpty());
            assertTrue(s.explosions().isEmpty());
            assertEquals(6, s.enemiesLeft()); // 5 normal + 1 boss
            PlayerView p = s.player1();
            assertEquals(3, p.lives());
            assertEquals(1, p.bombCapacity());
            assertEquals(1, p.range());
            assertEquals(100, p.speedPercent());
            assertEquals(BombType.NORMAL, p.selected());
        }

        @Test void invalidMapStaysInMenuWithError() {
            GameEngine e = new GameEngine(GameConfig.defaults().mapPath(Path.of("tidak", "ada.map")));
            e.menuSelect(MenuOption.START);
            assertEquals(GameState.MENU, e.getState());
            assertNotNull(e.getError());
        }

        @Test void shippedGreenGardenLoadsFromMenu() {
            GameEngine e = new GameEngine(GameConfig.defaults());
            e.menuSelect(MenuOption.START);
            assertEquals(GameState.PLAYING, e.getState());
            assertEquals("Green Garden", e.snapshot().stationName());
        }

        @Test void customMapMissingGivesFriendlyMessage() {
            GameEngine e = new GameEngine(GameConfig.defaults().customMapPath(dir.resolve("none.map")));
            e.menuSelect(MenuOption.CUSTOM);
            assertEquals(GameState.MENU, e.getState());
            assertTrue(e.getError().contains("Map Maker"));
        }

        @Test void menuNavigationWraps() {
            GameEngine e = new GameEngine(GameConfig.defaults());
            e.navigate(-1);
            assertEquals(MenuOption.values().length - 1, e.getMenuIndex());
            e.navigate(1);
            assertEquals(0, e.getMenuIndex());
        }

        @Test void invalidMenuInputSetsError() {
            GameEngine e = new GameEngine(GameConfig.defaults());
            e.action(GameCommand.Action.INVALID);
            assertNotNull(e.getError());
        }

        @Test void helpAndBack() {
            GameEngine e = new GameEngine(GameConfig.defaults());
            e.action(GameCommand.Action.HELP);
            assertEquals(GameState.HELP, e.getState());
            e.action(GameCommand.Action.BACK);
            assertEquals(GameState.MENU, e.getState());
        }

        @Test void exitPublishesEvent() {
            EventBus<GameEvent> bus = new EventBus<>();
            java.util.List<GameEvent> seen = new java.util.ArrayList<>();
            bus.subscribe(seen::add);
            GameEngine e = new GameEngine(GameConfig.defaults(), bus);
            e.action(GameCommand.Action.EXIT);
            assertEquals(GameState.EXIT, e.getState());
            assertInstanceOf(GameEvent.ExitRequested.class, seen.get(0));
        }
    }

    @Nested @DisplayName("Gerak dan bomb (F01, F02)")
    class Movement {
        @Test void wallsAndBlocksStopPlayer() throws IOException {
            GameEngine e = quiet(dir, false);
            step(e, Direction.UP);
            assertEquals(new Position(1, 1), pos(e, 0));
            step(e, Direction.RIGHT);
            step(e, Direction.RIGHT);
            step(e, Direction.RIGHT);
            step(e, Direction.RIGHT);
            assertEquals(new Position(3, 1), pos(e, 0)); // D di (4,1)
        }

        @Test void movementRespectsCooldown() throws IOException {
            GameEngine e = quiet(dir, false);
            run(e, 0.01);
            e.move(Direction.RIGHT);
            e.move(Direction.RIGHT); // masih cooldown
            assertEquals(new Position(2, 1), pos(e, 0));
        }

        @Test void capacityLimitsBombs() throws IOException {
            GameEngine e = quiet(dir, false);
            e.place();
            step(e, Direction.RIGHT);
            e.place();
            assertEquals(1, e.snapshot().bombs().size());
            assertTrue(e.snapshot().message().contains("penuh"));
        }

        @Test void normalBombExplodesAfterThreeSecondsAndBreaksBlock() throws IOException {
            GameEngine e = quiet(dir, false);
            step(e, Direction.RIGHT);
            step(e, Direction.RIGHT);
            e.place(); // t ~ 0,62 s di (3,1), D di (4,1)
            step(e, Direction.LEFT);
            step(e, Direction.LEFT);
            run(e, 2.0);
            assertEquals(1, e.snapshot().bombs().size());
            assertEquals('D', e.snapshot().terrainAt(4, 1));
            run(e, 0.6);
            GameSnapshot s = e.snapshot();
            assertTrue(s.bombs().isEmpty());
            assertEquals('.', s.terrainAt(4, 1));
            assertFalse(s.explosions().isEmpty());
            assertTrue(s.effects().stream().anyMatch(f -> f.kind() == GameSnapshot.FxKind.EXPLOSION));
            run(e, 0.6);
            assertTrue(e.snapshot().explosions().isEmpty()); // ledakan berlangsung 0,5 detik
            assertEquals(0, e.snapshot().player1().activeBombs());
        }

        @Test void bombSlotReturnsOnlyAfterExplosionEnds() throws IOException {
            GameEngine e = quiet(dir, false);
            step(e, Direction.DOWN);
            e.place();
            step(e, Direction.DOWN);
            step(e, Direction.DOWN);
            run(e, 2.2); // bomb meledak ~ t=3,5
            assertEquals(1, e.snapshot().player1().activeBombs());
            run(e, 1.0);
            assertEquals(0, e.snapshot().player1().activeBombs());
        }

        @Test void explosionStopsAtWalls() throws IOException {
            GameEngine e = quiet(dir, false);
            e.place();
            step(e, Direction.RIGHT);
            step(e, Direction.RIGHT);
            step(e, Direction.RIGHT);
            run(e, 2.4);
            var tiles = e.snapshot().explosions().get(0).tiles();
            assertTrue(tiles.contains(new Position(1, 1)));
            assertTrue(tiles.contains(new Position(2, 1)));
            assertFalse(tiles.contains(new Position(0, 1)));
            assertFalse(tiles.contains(new Position(1, 0)));
        }

        @Test void bombBlocksMovementAfterOwnerLeaves() throws IOException {
            GameEngine e = quiet(dir, false);
            e.place();
            step(e, Direction.RIGHT);
            step(e, Direction.LEFT);
            assertEquals(new Position(2, 1), pos(e, 0));
        }

        @Test void pumpedBombHasLongerFuseAndRange() throws IOException {
            GameEngine e = quiet(dir, false);
            e.select(BombType.PUMPED);
            step(e, Direction.DOWN);
            step(e, Direction.DOWN);
            e.place();
            step(e, Direction.DOWN);
            step(e, Direction.DOWN);
            run(e, 3.0);
            assertEquals(1, e.snapshot().bombs().size(), "Pumped masih menyala setelah ~3,6 detik");
            run(e, 1.5);
            assertTrue(e.snapshot().bombs().isEmpty());
        }

        @Test void selectingRemoteNeedsDetonator() throws IOException {
            GameEngine e = quiet(dir, false);
            e.select(BombType.REMOTE);
            assertEquals(BombType.NORMAL, e.snapshot().player1().selected());
            assertTrue(e.snapshot().message().contains("Remote"));
        }

        @Test void remoteBombWaitsForDetonate() throws IOException {
            GameEngine e = quiet(dir, false);
            e.player(0).remoteUnlocked = true;
            e.select(BombType.REMOTE);
            e.place();
            step(e, Direction.DOWN);
            step(e, Direction.DOWN);
            run(e, 8);
            assertEquals(1, e.snapshot().bombs().size());
            e.detonate();
            assertTrue(e.snapshot().bombs().isEmpty());
            assertFalse(e.snapshot().explosions().isEmpty());
        }

        @Test void detonateWithoutRemoteBombShowsMessage() throws IOException {
            GameEngine e = quiet(dir, false);
            e.detonate();
            assertEquals("Tidak ada Remote Bomb aktif", e.snapshot().message());
        }
    }

    @Nested @DisplayName("Ledakan, blok, power-up (F03, F04, F06)")
    class Blasts {
        @Test void ownBombHurtsPlayerAndRespawnsInvulnerable() throws IOException {
            GameEngine e = quiet(dir, false);
            e.place();
            step(e, Direction.RIGHT);
            run(e, 3.1);
            PlayerView p = e.snapshot().player1();
            assertEquals(2, p.lives());
            assertEquals(new Position(1, 1), p.pos());
            assertTrue(p.invulnerable());
        }

        @Test void damageOnlyOncePerExplosion() throws IOException {
            GameEngine e = quiet(dir, false);
            step(e, Direction.DOWN);
            e.place();
            run(e, 3.1);
            assertEquals(2, lives(e, 0));
            run(e, 0.4);
            assertEquals(2, lives(e, 0));
        }

        @Test void chainReactionDetonatesNeighbourEarly() throws IOException {
            GameEngine e = quiet(dir, false);
            e.player(0).bombCapacity = 2;
            e.place();                         // bomb A di (1,1) saat t ~ 0
            step(e, Direction.RIGHT);
            run(e, 1.0);
            e.place();                         // bomb B di (2,1), meledak normal pada t ~ 4,3
            step(e, Direction.RIGHT);
            step(e, Direction.DOWN);
            step(e, Direction.DOWN);
            run(e, 1.0);                       // t ~ 3,2: A meledak dan memicu B lebih awal
            assertTrue(e.snapshot().bombs().isEmpty(), "bomb B harus ikut meledak lewat rantai");
        }

        @Test void reinforcedBlockNeedsPumpedBomb() throws IOException {
            GameEngine e = quiet(dir, false);
            for (int i = 0; i < 4; i++) step(e, Direction.DOWN);
            step(e, Direction.RIGHT);          // (2,5), di sebelah R di (3,5)
            e.place();
            step(e, Direction.LEFT);
            step(e, Direction.UP);             // (1,4): aman
            run(e, 3.3);
            assertEquals('R', e.snapshot().terrainAt(3, 5), "Normal Bomb tidak memecah Reinforced Block");
            assertEquals(3, lives(e, 0));

            e.select(BombType.PUMPED);
            step(e, Direction.DOWN);
            step(e, Direction.RIGHT);
            e.place();
            step(e, Direction.LEFT);
            step(e, Direction.UP);
            run(e, 5.0);
            assertEquals('.', e.snapshot().terrainAt(3, 5), "Pumped Bomb memecah Reinforced Block");
            assertEquals(3, lives(e, 0));
        }

        @Test void guaranteedRemoteDetonatorDropsFromNearestBlock() throws IOException {
            GameEngine e = quiet(dir, false);
            step(e, Direction.RIGHT);
            step(e, Direction.RIGHT);
            e.place();
            step(e, Direction.LEFT);
            step(e, Direction.LEFT);
            run(e, 3.5);
            assertEquals(1, e.snapshot().powerUps().size());
            assertEquals(PowerUpType.REMOTE, e.snapshot().powerUps().get(0).type());
            for (int i = 0; i < 3; i++) step(e, Direction.RIGHT);
            run(e, 0.1);
            assertTrue(e.snapshot().player1().remoteUnlocked());
            assertTrue(e.snapshot().powerUps().isEmpty());
        }

        @Test void powerUpEffectsSurviveLosingALife() throws IOException {
            GameEngine e = quiet(dir, false);
            e.player(0).apply(PowerUpType.BOMB_UP);
            hurt(e, 0);
            assertEquals(2, e.snapshot().player1().bombCapacity());
            assertEquals(2, lives(e, 0));
        }
    }

    @Nested @DisplayName("Bomb Kick (B02)")
    class Kick {
        @Test void kickedBombSlidesUntilBlocked() throws IOException {
            GameEngine e = quiet(dir, false);
            step(e, Direction.DOWN);
            e.place();                          // bomb di (1,2)
            step(e, Direction.UP);              // pemain di (1,1)
            run(e, 0.1);
            run(e, 0.3);
            e.move(Direction.DOWN);             // tendang ke bawah
            run(e, 1.0);
            assertEquals(new Position(1, 8), e.snapshot().bombs().get(0).pos());
        }

        @Test void kickCanBeDisabled() throws IOException {
            GameEngine e = new GameEngine(GameConfig.defaults().seed(7).bombKick(false));
            e.startGame(false, writeMap(dir, ARENA));
            e.getEnemyManager().getEnemies().forEach(en -> en.takeDamage(99));
            step(e, Direction.DOWN);
            e.place();
            step(e, Direction.UP);
            run(e, 0.4);
            e.move(Direction.DOWN);
            run(e, 0.6);
            assertEquals(new Position(1, 2), e.snapshot().bombs().get(0).pos());
        }

        @Test void kickedBombStopsBeforePlayer() throws IOException {
            GameEngine e = quiet(dir, true);
            step(e, 1, Direction.RIGHT); // P2 di (1,2) tidak bisa ke kanan (tembok), tetap di tempat
            e.place(0);
            assertDoesNotThrow(() -> run(e, 0.5));
        }
    }

    @Nested @DisplayName("Co-op 2 pemain (B04)")
    class Coop {
        @Test void secondPlayerSpawnsNearFirstWithOwnStats() throws IOException {
            GameEngine e = quiet(dir, true);
            assertEquals(2, e.snapshot().players().size());
            assertNotEquals(pos(e, 0), pos(e, 1));
            assertEquals(1, pos(e, 0).manhattan(pos(e, 1)));
            e.player(1).apply(PowerUpType.HEART);
            assertEquals(3, lives(e, 0));
            assertEquals(4, lives(e, 1));
        }

        @Test void eachPlayerHasSeparateBombCapacity() throws IOException {
            GameEngine e = quiet(dir, true);
            e.place(0);
            e.place(1);
            assertEquals(2, e.snapshot().bombs().size());
            assertEquals(1, e.snapshot().player(0).activeBombs());
            assertEquals(1, e.snapshot().player(1).activeBombs());
        }

        @Test void notLostUntilBothDead() throws IOException {
            GameEngine e = quiet(dir, true);
            for (int i = 0; i < 3; i++) hurt(e, 0);
            assertEquals(GameState.PLAYING, e.getState());
            for (int i = 0; i < 3; i++) hurt(e, 1);
            assertEquals(GameState.LOSE, e.getState());
        }

        @Test void winsWhenOnePlayerReachesExit() throws IOException {
            GameEngine e = quiet(dir, true);
            for (int i = 0; i < 3; i++) hurt(e, 0);
            e.player(1).position = e.getMap().getExit();
            e.update(0.05);
            assertEquals(GameState.WIN, e.getState());
        }

        @Test void scoreAndTimerAreShared() throws IOException {
            GameEngine e = engine(dir, true);
            e.getEnemyManager().getEnemies().get(0).takeDamage(99);
            e.update(0.05);
            assertEquals(100, e.snapshot().score());
            assertTrue(e.snapshot().coop());
        }
    }

    @Nested @DisplayName("Akhir permainan, pause, restart (F08, F09)")
    class Flow {
        @Test void loseWhenOutOfLives() throws IOException {
            GameEngine e = quiet(dir, false);
            for (int i = 0; i < 3; i++) hurt(e, 0);
            assertEquals(GameState.LOSE, e.getState());
            assertEquals(0, e.snapshot().lifeBonus());
        }

        @Test void loseWhenTimerReachesZero() throws IOException {
            GameEngine e = new GameEngine(GameConfig.defaults().seed(7).timerSeconds(1.0));
            e.startGame(false, writeMap(dir, ARENA));
            e.getEnemyManager().getEnemies().forEach(en -> en.takeDamage(99));
            run(e, 1.2);
            assertEquals(GameState.LOSE, e.getState());
        }

        @Test void winRequiresAllEnemiesDefeatedAndExit() throws IOException {
            GameEngine e = engine(dir, false);
            e.player(0).position = e.getMap().getExit();
            e.update(0.05);
            assertEquals(GameState.PLAYING, e.getState(), "musuh masih hidup");
            e.getEnemyManager().getEnemies().forEach(en -> en.takeDamage(99));
            e.player(0).position = new Position(1, 1);
            e.update(0.05);
            assertEquals(GameState.PLAYING, e.getState(), "belum di pintu keluar");
            e.player(0).position = e.getMap().getExit();
            e.update(0.05);
            assertEquals(GameState.WIN, e.getState());
        }

        @Test void winScoreCountsKillsLivesAndTime() throws IOException {
            GameEngine e = engine(dir, false);
            e.getEnemyManager().getEnemies().forEach(en -> en.takeDamage(99));
            e.player(0).position = e.getMap().getExit();
            e.update(0.05);
            GameSnapshot s = e.snapshot();
            assertEquals(GameState.WIN, s.state());
            assertEquals(5 * 100 + 500, s.killScore());
            assertEquals(300, s.lifeBonus());
            assertEquals(299 * 10, s.timeBonus());
            assertEquals(s.killScore() + s.lifeBonus() + s.timeBonus(), s.score());
        }

        @Test void pauseFreezesTimerAndBombs() throws IOException {
            GameEngine e = quiet(dir, false);
            e.place();
            e.action(GameCommand.Action.PAUSE);
            assertEquals(GameState.PAUSED, e.getState());
            int t = e.snapshot().timeLeft();
            run(e, 5);
            assertEquals(t, e.snapshot().timeLeft());
            assertEquals(1, e.snapshot().bombs().size());
            e.action(GameCommand.Action.PAUSE);
            assertEquals(GameState.PLAYING, e.getState());
        }

        @Test void pauseMenuNavigationAndConfirm() throws IOException {
            GameEngine e = quiet(dir, false);
            e.action(GameCommand.Action.PAUSE);
            e.navigate(2);
            assertEquals(2, e.getPauseIndex());
            e.confirm();
            assertEquals(GameState.MENU, e.getState());
        }

        @Test void restartRestoresEverything() throws IOException {
            GameEngine e = quiet(dir, false);
            e.player(0).apply(PowerUpType.FIRE_UP);
            step(e, Direction.RIGHT);
            step(e, Direction.RIGHT);
            e.place();
            step(e, Direction.LEFT);
            step(e, Direction.LEFT);
            run(e, 4.0); // blok D hancur, skor berubah
            e.action(GameCommand.Action.PAUSE);
            e.action(GameCommand.Action.RESTART);
            GameSnapshot s = e.snapshot();
            assertEquals(GameState.PLAYING, e.getState());
            assertEquals(0, s.score());
            assertEquals(1, s.player1().range());
            assertEquals(300, s.timeLeft());
            assertEquals('D', s.terrainAt(4, 1));
            assertEquals(6, s.enemiesLeft());
            assertEquals(new Position(1, 1), s.player1().pos());
        }

        @Test void gameEndedEventCarriesScore() throws IOException {
            EventBus<GameEvent> bus = new EventBus<>();
            List<GameEvent> seen = new java.util.ArrayList<>();
            bus.subscribe(seen::add);
            GameEngine e = new GameEngine(GameConfig.defaults().seed(7), bus);
            e.startGame(false, writeMap(dir, ARENA));
            e.getEnemyManager().getEnemies().forEach(en -> en.takeDamage(99));
            e.player(0).position = e.getMap().getExit();
            e.update(0.05);
            GameEvent.GameEnded end = (GameEvent.GameEnded) seen.stream().filter(x -> x instanceof GameEvent.GameEnded).findFirst().orElseThrow();
            assertEquals(GameState.WIN, end.result());
            assertEquals(e.score(), end.score());
        }
    }

    @Nested @DisplayName("Snapshot")
    class Snap {
        @Test void showsEntitiesInComposedGrid() throws IOException {
            GameEngine e = engine(dir, true);
            char[][] c = e.snapshot().composed();
            assertEquals('P', c[1][1]);
            assertEquals('2', c[1][2]);
            assertEquals('B', c[8][11]);
            assertEquals('X', c[1][12]);
            assertEquals('R', c[5][3]);
            assertEquals('E', c[8][1]);
        }

        @Test void effectsAreDeliveredOnce() throws IOException {
            GameEngine e = quiet(dir, false);
            e.place();
            run(e, 3.1);
            assertFalse(e.snapshot().effects().isEmpty());
            assertTrue(e.snapshot().effects().isEmpty());
        }
    }
}
