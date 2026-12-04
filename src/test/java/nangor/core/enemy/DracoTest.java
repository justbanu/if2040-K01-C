package nangor.core.enemy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import nangor.core.entity.Player;
import nangor.core.map.Position;
import org.junit.jupiter.api.Test;

/** F05.3: Draco diuji sendirian memakai konteks palsu (manfaat Dependency Inversion). */
class DracoTest {
    private static final class Arena implements BossContext {
        final Player player = new Player(1, new Position(5, 5));
        final Set<Position> walls = new java.util.HashSet<>();
        final List<AttackPattern> warnings = new ArrayList<>();
        AttackPattern wanted;
        Draco draco;
        long now;
        int hits;

        Arena() { draco = new Draco(2, new Position(8, 5), this); }

        void run(long millis) {
            for (long end = now + millis; now < end;) {
                now += 10;
                draco.update(now);
            }
        }

        /** Memulai warning pola tertentu pada waktu 10 ms. */
        void start(AttackPattern pattern) {
            wanted = pattern;
            run(10);
            assertEquals(pattern, draco.lastPattern());
        }

        @Override public Player nearestPlayer(Position from) { return player; }
        @Override public Player playerAt(Position p) { return player.position().equals(p) ? player : null; }
        @Override public boolean enemyCanEnter(Position p, Enemy self) { return open(p); }
        @Override public Position pathStep(Position target, Enemy self) { return target; }
        @Override public boolean hurt(Player p) { hits++; return true; }
        @Override public List<Player> players() { return List.of(player); }
        @Override public boolean inArena(Position p) { return p.x() >= 1 && p.x() <= 12 && p.y() >= 1 && p.y() <= 8; }
        @Override public boolean open(Position p) { return inArena(p) && !walls.contains(p); }
        @Override public boolean bossCanEnter(Position p, Enemy self) { return open(p); }
        @Override public int choose(int bound) {
            return wanted == null ? 0 : Math.max(0, draco.eligible(player.position()).indexOf(wanted));
        }
        @Override public void warn(Enemy boss, AttackPattern pattern) { warnings.add(pattern); }
    }

    @Test
    void warningCooldownAndVulnerabilityBoundaries() {
        Arena a = new Arena();
        a.start(AttackPattern.FIRE_BREATH);
        Set<Position> locked = a.draco.warningTiles();
        a.player.moveTo(new Position(8, 2));
        a.run(990);
        assertEquals("WARNING", a.draco.stageName());
        assertEquals(locked, a.draco.warningTiles(), "target terkunci");
        a.run(10);
        assertEquals("ACTIVE", a.draco.stageName());
        a.run(1000);
        assertEquals("COOLDOWN", a.draco.stageName());
        assertTrue(a.draco.vulnerable(a.now));
        a.run(3990);
        assertTrue(a.draco.vulnerable(a.now));
        a.run(10);
        assertFalse(a.draco.vulnerable(a.now));
        a.run(990);
        assertEquals("COOLDOWN", a.draco.stageName());
        a.run(10);
        assertEquals("WARNING", a.draco.stageName());
    }

    @Test
    void phaseDurations() {
        assertEquals(1000, AttackPattern.FIRE_BREATH.duration(1));
        assertEquals(500, AttackPattern.FIRE_BREATH.duration(2));
        assertEquals(1000, AttackPattern.SWOOP.duration(1));
        assertEquals(500, AttackPattern.SWOOP.duration(2));
        assertEquals(750, AttackPattern.BITE.duration(2));
        assertEquals(1000, AttackPattern.WING_GUST.duration(2));
    }

    @Test
    void phaseTwoWidensBiteAndWingGust() {
        Arena one = new Arena();
        one.player.moveTo(new Position(7, 5));
        one.start(AttackPattern.BITE);
        assertEquals(1, one.draco.warningTiles().size());

        Arena two = new Arena();
        two.draco.damage(4);
        assertEquals(2, two.draco.phase());
        two.player.moveTo(new Position(6, 5));
        two.start(AttackPattern.BITE);
        assertEquals(2, two.draco.warningTiles().size());

        Arena gust = new Arena();
        gust.start(AttackPattern.WING_GUST);
        assertEquals(8, gust.draco.warningTiles().size());
        Arena wide = new Arena();
        wide.draco.damage(4);
        wide.start(AttackPattern.WING_GUST);
        assertEquals(24, wide.draco.warningTiles().size());
    }

    @Test
    void sameAttackIsNotRepeatedWhenAlternativesExist() {
        Arena a = new Arena();
        a.run(60_000);
        assertTrue(a.warnings.size() > 3);
        for (int i = 1; i < a.warnings.size(); i++) {
            assertNotEquals(a.warnings.get(i - 1), a.warnings.get(i));
        }
    }

    @Test
    void biteAndWingGustDoNotOpenVulnerability() {
        Arena a = new Arena();
        a.start(AttackPattern.WING_GUST);
        a.run(2000);
        assertEquals("COOLDOWN", a.draco.stageName());
        assertFalse(a.draco.vulnerable(a.now));
    }

    @Test
    void oneHitPerActivation() {
        Arena a = new Arena();
        a.player.moveTo(new Position(7, 5));
        a.start(AttackPattern.FIRE_BREATH);
        a.run(2000);
        assertEquals(1, a.hits);
    }

    @Test
    void swoopMovesTowardTargetAndStopsAtObstacle() {
        Arena a = new Arena();
        a.start(AttackPattern.SWOOP);
        a.walls.add(new Position(6, 5));
        a.run(2000);
        assertEquals(new Position(7, 5), a.draco.position());
    }
}
