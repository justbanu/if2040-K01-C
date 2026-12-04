package nangor.core;

import static nangor.core.Rig.at;
import static org.junit.jupiter.api.Assertions.*;

import nangor.core.bomb.Bomb;
import nangor.core.bomb.BombType;
import nangor.core.entity.Player;
import nangor.core.map.Block;
import nangor.core.map.Direction;
import nangor.core.map.PowerUpType;
import org.junit.jupiter.api.Test;

/** B02, B04, dan perisai. */
class BonusRulesTest {
    private static void second(Rig r, GameCommand.PlayerCommand command) {
        r.send(new GameCommand.ForPlayer(1, command));
    }

    @Test
    void kickedBombSlidesKeepsFuseAndStopsAtWall() {
        Rig r = Rig.bonus(false);
        Bomb bomb = r.addBomb(BombType.NORMAL, r.player(), at(2, 1));
        r.player().moveTo(at(3, 1));
        r.move(Direction.LEFT);
        assertEquals(Direction.LEFT, bomb.slideDirection());
        assertEquals(at(3, 1), r.player().position());
        r.advance(100);
        assertEquals(at(1, 1), bomb.position());
        r.advance(100);
        assertFalse(bomb.sliding());
        r.advance(2790);
        assertTrue(bomb.armed());
        r.advance(10);
        assertFalse(bomb.armed());
    }

    @Test
    void slideStopsAtBlockBombAndPlayer() {
        Rig r = Rig.bonus(true);
        Bomb bomb = r.addBomb(BombType.REMOTE, r.player(), at(1, 1));
        r.player().moveTo(at(1, 2));
        r.second().moveTo(at(2, 1));
        bomb.kick(Direction.RIGHT, r.world().now());
        r.advance(100);
        assertEquals(at(1, 1), bomb.position(), "player");
        r.second().moveTo(at(5, 3));
        Bomb other = r.addBomb(BombType.REMOTE, r.player(), at(2, 1));
        bomb.kick(Direction.RIGHT, r.world().now());
        r.advance(100);
        assertEquals(at(1, 1), bomb.position(), "bomb lain");
        r.world().bombs().removeIf(b -> b == other);
        r.world().blocks().put(at(2, 1), Block.REINFORCED);
        bomb.kick(Direction.RIGHT, r.world().now());
        r.advance(100);
        assertEquals(at(1, 1), bomb.position(), "block");
    }

    @Test
    void slidingIntoFlameChains() {
        Rig r = Rig.bonus(false);
        Bomb moving = r.addBomb(BombType.REMOTE, r.player(), at(1, 1));
        r.player().moveTo(at(1, 2));
        r.explode(r.addBomb(BombType.NORMAL, r.player(), at(3, 1)));
        moving.kick(Direction.RIGHT, r.world().now());
        r.advance(100);
        assertFalse(moving.armed());
        assertEquals(2, r.world().explosions().size());
    }

    @Test
    void cooperativePlayersOwnTheirBombsAndPowerUps() {
        Rig r = Rig.bonus(true);
        Player p2 = r.second();
        assertNotEquals(r.player().position(), p2.position());
        p2.moveTo(at(3, 1));
        r.place();
        second(r, GameCommand.BombAction.PLACE);
        second(r, GameCommand.BombAction.PLACE);
        assertEquals(2, r.world().bombs().size());
        r.move(Direction.RIGHT);
        assertTrue(r.player().remoteUnlocked());
        assertFalse(p2.remoteUnlocked());
        assertFalse(r.world().powerUps().containsKey(at(2, 1)));
        r.world().powerUps().put(at(2, 1), PowerUpType.HEART);
        second(r, new GameCommand.Move(Direction.LEFT));
        assertEquals(at(2, 1), p2.position(), "co-op: pemain boleh menempati tile yang sama");
        assertEquals(4, p2.lives());
        assertEquals(3, r.player().lives());
    }

    @Test
    void heartDoesNotReviveDeadPartner() {
        Rig r = Rig.bonus(true);
        for (int i = 0; i < 3; i++) {
            r.second().loseLife(r.world().now());
        }
        r.world().powerUps().put(at(2, 1), PowerUpType.HEART);
        r.move(Direction.RIGHT);
        assertEquals(4, r.player().lives());
        assertEquals(0, r.second().lives());
    }

    @Test
    void remoteDetonationOnlyAffectsOwnBombs() {
        Rig r = Rig.bonus(true);
        r.player().collect(PowerUpType.REMOTE);
        r.player().moveTo(at(5, 3));
        Bomb mine = r.addBomb(BombType.REMOTE, r.player(), at(1, 1));
        Bomb theirs = r.addBomb(BombType.REMOTE, r.second(), at(11, 1));
        second(r, GameCommand.BombAction.DETONATE);
        assertTrue(mine.armed());
        assertFalse(theirs.armed());
    }

    @Test
    void survivorCanWinAndBothDeadLoses() {
        Rig r = Rig.bonus(true);
        for (int i = 0; i < 3; i++) {
            r.player().loseLife(r.world().now());
        }
        r.advance(500);
        assertEquals(GameState.PLAYING, r.game.state());
        r.second().moveTo(r.world().map().exit());
        r.advance(10);
        assertEquals(GameState.WIN, r.game.state());

        Rig loss = Rig.bonus(true);
        for (Player p : loss.world().players()) {
            for (int i = 0; i < 3; i++) {
                p.loseLife(loss.world().now());
            }
        }
        loss.advance(10);
        assertEquals(GameState.LOSE, loss.game.state());
    }

    @Test
    void shieldIsPersonalAndHasCooldown() {
        Rig r = Rig.bonus(true);
        Player p2 = r.second();
        second(r, GameCommand.BombAction.SHIELD);
        assertTrue(p2.invulnerable(r.world().now()));
        assertFalse(r.player().invulnerable(r.world().now()));
        r.advance(2000);
        second(r, GameCommand.BombAction.SHIELD);
        assertFalse(p2.invulnerable(r.world().now()));
        r.advance(10_000);
        second(r, GameCommand.BombAction.SHIELD);
        assertTrue(p2.invulnerable(r.world().now()));
    }
}
