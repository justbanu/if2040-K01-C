package nangor.core;

import static nangor.core.Rig.at;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import nangor.core.bomb.Bomb;
import nangor.core.bomb.BombType;
import nangor.core.bomb.Explosion;
import nangor.core.enemy.Enemy;
import nangor.core.entity.Player;
import nangor.core.map.Block;
import nangor.core.map.Direction;
import nangor.core.map.Position;
import nangor.core.map.PowerUpType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** F00-F04 dan F06. */
class PlayerAndBombRulesTest {
    @Test
    void initialState() {
        Rig r = Rig.playing();
        assertEquals(6, r.world().enemies().size());
        assertEquals(3, r.player().lives());
        assertEquals(1, r.player().bombCapacity());
        assertEquals(1, r.player().blastRange());
        assertEquals(BombType.NORMAL, r.player().selected());
        assertEquals(0, r.view().score());
        assertEquals(300, r.view().secondsLeft());
        assertEquals(0, r.world().bombs().size() + r.world().explosions().size());
    }

    @Test
    void movementCollisionAndCooldown() {
        Rig r = Rig.isolated();
        r.move(Direction.UP);
        assertEquals(at(1, 1), r.player().position(), "dinding");
        r.move(Direction.RIGHT);
        r.move(Direction.RIGHT);
        assertEquals(at(2, 1), r.player().position(), "cooldown");
        r.advance(300);
        r.move(Direction.RIGHT);
        r.advance(300);
        r.move(Direction.RIGHT);
        assertEquals(at(3, 1), r.player().position(), "block destructible");
    }

    @Test
    void walkingIntoEnemyCostsALife() {
        Rig r = Rig.playing();
        r.enemy(0).moveTo(at(1, 2));
        r.move(Direction.DOWN);
        assertEquals(2, r.player().lives());
        assertNotEquals(r.enemy(0).position(), r.player().position());
    }

    @Test
    void respawnUsesNearestFreeTileWithInvulnerability() {
        Rig r = Rig.isolated();
        r.place();
        r.move(Direction.RIGHT);
        assertTrue(r.game.session().damage().hurt(r.player()));
        assertEquals(at(2, 1), r.player().position(), "spawn terisi bomb");
        r.advance(1490);
        assertFalse(r.game.session().damage().hurt(r.player()));
        r.advance(10);
        assertTrue(r.game.session().damage().hurt(r.player()));
    }

    @Test
    void respawnCollectsPowerUpOnLandingTile() {
        Rig r = Rig.isolated();
        r.world().powerUps().put(at(1, 1), PowerUpType.HEART);
        r.player().moveTo(at(5, 4));
        r.game.session().damage().hurt(r.player());
        assertEquals(3, r.player().lives());
        assertFalse(r.world().powerUps().containsKey(at(1, 1)));
    }

    @Test
    void normalBombFuseFlameAndSlotReturn() {
        Rig r = Rig.isolated();
        r.place();
        r.move(Direction.RIGHT);
        r.advance(300);
        r.move(Direction.RIGHT);
        r.advance(2690);
        assertEquals(0, r.world().explosions().size());
        r.advance(10);
        assertEquals(1, r.world().explosions().size());
        r.place();
        assertEquals(1, r.world().bombs().size(), "slot masih tertahan selama api");
        r.advance(500);
        assertEquals(0, r.world().bombs().size());
        assertEquals(0, r.world().explosions().size());
    }

    @Test
    void pumpedBombRangeCapFuseAndImmutableType() {
        Rig r = Rig.isolated();
        for (int i = 0; i < 10; i++) {
            r.player().collect(PowerUpType.FIRE_UP);
        }
        r.select(BombType.PUMPED);
        r.place();
        r.select(BombType.NORMAL);
        Bomb bomb = r.world().bombs().all().get(0);
        assertEquals(BombType.PUMPED, bomb.type());
        assertEquals(7, bomb.range());
        r.player().moveTo(at(5, 3));
        r.advance(4490);
        assertEquals(0, r.world().explosions().size());
        r.advance(10);
        assertEquals(1, r.world().explosions().size());
    }

    @Test
    void remoteNeedsDetonatorAndHasNoFuse() {
        Rig r = Rig.isolated();
        r.select(BombType.REMOTE);
        assertEquals(BombType.NORMAL, r.player().selected());
        r.move(Direction.RIGHT);
        assertTrue(r.player().remoteUnlocked());
        r.select(BombType.REMOTE);
        r.player().collect(PowerUpType.BOMB_UP);
        r.place();
        r.advance(300);
        r.move(Direction.RIGHT);
        r.place();
        r.player().moveTo(at(5, 3));
        r.advance(20_000);
        assertEquals(0, r.world().explosions().size());
        r.detonate();
        assertEquals(2, r.world().explosions().size());
        r.detonate();
        assertEquals(2, r.world().explosions().size());
    }

    @Test
    void bombCannotBeReEnteredAndChainsOnce() {
        Rig r = Rig.isolated();
        r.player().collect(PowerUpType.BOMB_UP);
        r.place();
        r.move(Direction.RIGHT);
        r.advance(300);
        r.move(Direction.LEFT);
        assertEquals(at(2, 1), r.player().position());
        r.player().collect(PowerUpType.REMOTE);
        r.select(BombType.REMOTE);
        r.place();
        r.player().moveTo(at(5, 3));
        r.advance(2700);
        assertEquals(2, r.world().explosions().size());
        assertTrue(r.world().bombs().all().stream().noneMatch(Bomb::armed));
    }

    @Test
    void destroyedBlockStopsRayAndIsExcluded() {
        Rig r = Rig.isolated();
        r.player().moveTo(at(3, 1));
        r.player().collect(PowerUpType.FIRE_UP);
        r.explode(r.addBomb(BombType.NORMAL, r.player(), at(3, 1)));
        Explosion e = r.world().explosions().all().get(0);
        assertFalse(r.world().blocks().containsKey(at(4, 1)));
        assertFalse(e.covers(at(4, 1)));
        assertFalse(e.covers(at(5, 1)));
        assertFalse(e.covers(at(3, 0)));
    }

    @ParameterizedTest
    @EnumSource(BombType.class)
    void onlyPumpedDestroysReinforcedBlock(BombType type) {
        Rig r = Rig.isolated();
        r.explode(r.addBomb(type, r.player(), at(3, 4)));
        assertEquals(type != BombType.PUMPED, r.world().blocks().get(at(4, 4)) == Block.REINFORCED);
        assertFalse(r.world().explosions().all().get(0).covers(at(4, 4)));
        assertFalse(r.world().explosions().all().get(0).covers(at(5, 4)));
    }

    @Test
    void oneDamagePerExplosionActivation() {
        Rig r = Rig.playing();
        Enemy target = r.enemy(0);
        target.moveTo(at(2, 1));
        r.player().respawnAt(at(1, 1), 10_000);
        r.explode(r.addBomb(BombType.NORMAL, r.player(), at(1, 1)));
        r.advance(400);
        assertFalse(target.alive());
        assertEquals(100, r.view().score());
        assertEquals(3, r.player().lives());
    }

    @Test
    void powerUpCapsPersistAndResetOnRestart() {
        Rig r = Rig.isolated();
        Player p = r.player();
        for (PowerUpType type : PowerUpType.values()) {
            for (int i = 0; i < 10; i++) {
                p.collect(type);
            }
        }
        assertEquals(3, p.bombCapacity());
        assertEquals(5, p.blastRange());
        assertEquals(5, p.lives());
        assertEquals(150, p.moveInterval());
        r.game.session().damage().hurt(p);
        assertEquals(3, p.bombCapacity());
        r.send(GameCommand.Action.PAUSE);
        r.send(GameCommand.Action.RESTART);
        assertEquals(1.0, r.player().speed());
        assertFalse(r.player().remoteUnlocked());
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.299999, 0.30})
    void dropChanceIsThirtyPercent(double roll) {
        // Remote jaminan sudah ada di map, jadi block tidak pernah menjatuhkan Remote kedua.
        List<PowerUpType> pool = List.of(PowerUpType.BOMB_UP, PowerUpType.FIRE_UP, PowerUpType.SPEED_UP, PowerUpType.HEART);
        for (int i = 0; i < pool.size(); i++) {
            Rig r = new Rig(new FixedRandom(roll, i));
            r.send(GameCommand.Action.START);
            r.explode(r.addBomb(BombType.NORMAL, r.player(), at(3, 1)));
            Position tile = at(4, 1);
            assertEquals(roll < 0.3 ? pool.get(i) : null, r.world().powerUps().get(tile));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void maxedStatsLeaveOnlyHeart(int selection) {
        Rig r = new Rig(new FixedRandom(0, selection));
        r.send(GameCommand.Action.START);
        for (PowerUpType type : List.of(PowerUpType.BOMB_UP, PowerUpType.FIRE_UP, PowerUpType.SPEED_UP)) {
            for (int i = 0; i < 5; i++) {
                r.player().collect(type);
            }
        }
        r.explode(r.addBomb(BombType.NORMAL, r.player(), at(3, 1)));
        assertEquals(PowerUpType.HEART, r.world().powerUps().get(at(4, 1)));
    }

    private static final class FixedRandom extends Random {
        private static final long serialVersionUID = 1L;
        private final double roll;
        private final int selection;

        FixedRandom(double roll, int selection) {
            this.roll = roll;
            this.selection = selection;
        }

        @Override public double nextDouble() { return roll; }
        @Override public int nextInt(int bound) { return selection % bound; }
    }
}
