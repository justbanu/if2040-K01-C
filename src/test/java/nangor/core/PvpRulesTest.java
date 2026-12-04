package nangor.core;

import static nangor.core.Rig.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Properties;
import nangor.core.bomb.Bomb;
import nangor.core.bomb.BombType;
import nangor.core.entity.Player;
import nangor.core.map.Direction;
import nangor.core.map.MapDefinition;
import nangor.core.map.MapLoader;
import nangor.core.map.MapValidationException;
import nangor.core.map.PowerUpType;
import nangor.core.rules.PvpRules;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PvpRulesTest {
    private static Rig pvp() {
        Rig rig = new Rig();
        rig.game.configurePvp(true);
        rig.send(GameCommand.Action.START);
        return rig;
    }

    @Test
    void pvpMapLoadsAndOnlyThePvpValidatorAcceptsIt() throws MapValidationException {
        MapDefinition map = MapLoader.loadPvp(null);
        assertEquals(at(1, 1), map.playerSpawn());
        assertEquals(at(12, 8), map.secondSpawn());
        assertThrows(MapValidationException.class, () -> MapLoader.parse(map.rows(), new Properties()));
        List<String> oneSpawn = map.rows().stream().map(r -> r.replace("...P#", "....#")).toList();
        assertThrows(MapValidationException.class, () -> MapLoader.parsePvp(oneSpawn));
    }

    @Test
    void sessionStartsWithTwoPlayersFullCapacityAndNoEnemies() {
        Rig r = pvp();
        assertEquals(GameState.PLAYING, r.game.state());
        assertEquals(at(1, 1), r.player().position());
        assertEquals(at(12, 8), r.second().position());
        assertEquals(PvpRules.BOMB_CAPACITY, r.player().bombCapacity());
        assertTrue(r.world().enemies().all().isEmpty());
        assertNull(r.world().boss());
        assertEquals("PVP", r.view().bossStage());
    }

    @ParameterizedTest
    @CsvSource({"NORMAL, 3000", "PUMPED, 1000", "REMOTE, 0"})
    void blockingWithShieldShortensCooldownByBombType(BombType type, long expected) {
        Rig r = pvp();
        Player p = r.player();
        r.send(GameCommand.BombAction.SHIELD);
        assertEquals(PvpRules.SHIELD_COOLDOWN_MILLIS, p.shieldCooldown(r.world().now()));
        r.explode(r.addBomb(type, r.second(), p.position()));
        r.advance(10);
        assertEquals(3, p.lives());
        assertTrue(p.shieldCooldown(r.world().now()) <= expected);
    }

    @Test
    void threeBombsAtOnceAndSlotReturnsTheMomentABombExplodes() {
        Rig r = pvp();
        Bomb first = r.addBomb(BombType.NORMAL, r.player(), at(6, 4));
        r.addBomb(BombType.NORMAL, r.player(), at(9, 4));
        r.place();
        assertEquals(3, r.world().armedBombsOwned(r.player()));
        r.move(Direction.RIGHT);
        r.advance(400);
        r.place();
        assertEquals(3, r.world().armedBombsOwned(r.player()));
        r.explode(first);
        r.place();
        assertEquals(3, r.world().armedBombsOwned(r.player()));
    }

    @Test
    void damagedPlayerStaysOnTileAndBecomesInvulnerable() {
        Rig r = pvp();
        Player p2 = r.second();
        r.explode(r.addBomb(BombType.NORMAL, r.player(), p2.position()));
        r.advance(10);
        assertEquals(2, p2.lives());
        assertEquals(at(12, 8), p2.position());
        assertTrue(p2.invulnerable(r.world().now()));
    }

    @Test
    void kickedNormalBombExplodesOnReachingRival() {
        Rig r = pvp();
        r.player().moveTo(at(1, 3));
        r.second().moveTo(at(6, 3));
        Bomb bomb = r.addBomb(BombType.NORMAL, r.player(), at(2, 3));
        r.move(Direction.RIGHT);
        r.advance(400);
        assertFalse(bomb.armed());
        assertEquals(2, r.second().lives());
        assertEquals(3, r.player().lives());
    }

    @Test
    void kickedPumpedBombJustStopsBeforeRival() {
        Rig r = pvp();
        r.player().moveTo(at(1, 3));
        r.second().moveTo(at(6, 3));
        Bomb bomb = r.addBomb(BombType.PUMPED, r.player(), at(2, 3));
        r.move(Direction.RIGHT);
        r.advance(600);
        assertTrue(bomb.armed());
        assertEquals(at(5, 3), bomb.position());
    }

    @Test
    void powerUpsArePersonalInPvp() {
        Rig r = pvp();
        r.world().powerUps().put(at(2, 1), PowerUpType.FIRE_UP);
        r.move(Direction.RIGHT);
        assertEquals(2, r.player().blastRange());
        assertEquals(1, r.second().blastRange());
    }

    /** Mengumpulkan jenis power-up yang muncul; arena dikosongkan tiap kali agar batas 3 tidak menghentikan spawn. */
    private static List<PowerUpType> spawned(Rig r, int rounds) {
        List<PowerUpType> seen = new java.util.ArrayList<>();
        for (int i = 0; i < rounds; i++) {
            r.advance(PvpRules.POWER_UP_MIN_DELAY_MILLIS + PvpRules.POWER_UP_EXTRA_DELAY_MILLIS);
            seen.addAll(r.world().powerUps().values());
            r.world().powerUps().clear();
        }
        assertEquals(GameState.PLAYING, r.game.state(), "ronde belum habis waktunya");
        return seen;
    }

    private static void max(Player player, PowerUpType type) {
        for (int i = 0; i < 5; i++) {
            player.collect(type);
        }
    }

    @Test
    void pvpSpawnsRemoteOnceAndNeverBombUp() {
        List<PowerUpType> seen = spawned(pvp(), 30);
        assertFalse(seen.contains(PowerUpType.BOMB_UP), "kapasitas PvP sudah maksimal sejak awal");
        assertEquals(1, seen.stream().filter(t -> t == PowerUpType.REMOTE).count());
    }

    @Test
    void statMaxedForOnlyOnePlayerStillSpawns() {
        Rig r = pvp();
        max(r.player(), PowerUpType.FIRE_UP);
        assertTrue(spawned(r, 30).contains(PowerUpType.FIRE_UP), "P2 belum maksimal");
    }

    @Test
    void statsMaxedForBothPlayersLeaveOnlyHeart() {
        Rig r = pvp();
        for (Player p : r.world().players()) {
            max(p, PowerUpType.FIRE_UP);
            max(p, PowerUpType.SPEED_UP);
            p.collect(PowerUpType.REMOTE);
        }
        assertEquals(java.util.Set.of(PowerUpType.HEART), java.util.Set.copyOf(spawned(r, 30)));
    }

    @Test
    void playersBlockEachOther() {
        Rig r = pvp();
        r.second().moveTo(at(2, 1));
        r.move(Direction.RIGHT);
        assertEquals(at(1, 1), r.player().position());
        assertEquals(3, r.player().lives());
    }

    @Test
    void choosingPvpTurnsCoopOffAndViceVersa() {
        Rig r = new Rig();
        r.game.configure(true);
        r.game.configurePvp(true);
        assertFalse(r.game.cooperative());
        r.game.configure(true);
        assertFalse(r.game.pvp());
    }

    @Test
    void powerUpsSpawnOnFreeTilesUpToTheLimit() {
        Rig r = pvp();
        r.advance(PvpRules.POWER_UP_MIN_DELAY_MILLIS - 10);
        assertTrue(r.world().powerUps().isEmpty());
        r.advance(PvpRules.POWER_UP_EXTRA_DELAY_MILLIS + 10);
        assertEquals(1, r.world().powerUps().size());
        r.advance(60_000);
        assertEquals(PvpRules.MAX_POWER_UPS, r.world().powerUps().size());
        r.world().powerUps().keySet().forEach(p -> {
            assertTrue(r.world().walkable(p));
            assertNull(r.world().playerAt(p));
        });
    }

    @Test
    void lastPlayerStandingWins() {
        Rig r = pvp();
        Player p2 = r.second();
        for (int i = 0; i < 3; i++) {
            r.explode(r.addBomb(BombType.NORMAL, r.player(), p2.position()));
            r.advance(Player.INVULNERABLE_MILLIS + 10);
        }
        assertEquals(GameState.WIN, r.game.state());
        assertEquals("P1 menang!", r.view().message());
    }
}
