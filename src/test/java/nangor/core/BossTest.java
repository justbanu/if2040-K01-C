package nangor.core;

import static nangor.core.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import nangor.core.enemy.Draco;
import nangor.core.enemy.DracoAttack;
import nangor.core.enemy.DracoState;
import nangor.core.enemy.Enemy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** F05 - Draco dan musuh biasa, diuji lewat engine yang sesungguhnya. */
class BossTest {
    @TempDir Path dir;
    GameEngine e;
    Draco d;

    @BeforeEach void setUp() throws IOException {
        e = engine(dir, false);
        e.getEnemyManager().getEnemies().stream().filter(x -> x != e.getEnemyManager().getBoss()).forEach(x -> x.takeDamage(99));
        d = e.getEnemyManager().getBoss();
        Player p = e.player(0);
        p.lives = 5;
        p.position = new Position(6, 3);
    }

    /** Menjalankan game sampai kondisi terpenuhi; gagal bila melebihi batas waktu. */
    private void runUntil(java.util.function.BooleanSupplier cond, double maxSeconds) {
        for (double t = 0; t < maxSeconds && !cond.getAsBoolean() && e.getState() == GameState.PLAYING; t += 0.05) {
            e.update(0.05);
            e.player(0).lives = Math.max(e.player(0).lives, 3); // jaga pemain tetap hidup selama pengamatan
        }
        assertTrue(cond.getAsBoolean(), "kondisi tidak tercapai dalam " + maxSeconds + " detik");
    }

    @Test void bossStartsFullHealthAndInvulnerable() {
        assertEquals(8, d.getHealth());
        assertFalse(d.isVulnerable());
        assertEquals(1, d.getPhase());
    }

    @Test void warningLastsOneSecondBeforeAttackIsActive() {
        runUntil(() -> d.getState() == DracoState.WARNING, 10);
        int lives = e.player(0).lives;
        for (int i = 0; i < 18; i++) e.update(0.05); // 0,9 detik
        assertEquals(DracoState.WARNING, d.getState());
        assertEquals(lives, e.player(0).lives, "peringatan tidak boleh melukai");
        for (int i = 0; i < 6; i++) e.update(0.05);
        assertEquals(DracoState.ATTACKING, d.getState());
    }

    @Test void snapshotShowsWarningThenAttackTiles() {
        runUntil(() -> d.getState() == DracoState.WARNING, 10);
        assertFalse(e.snapshot().warningTiles().isEmpty());
        assertTrue(e.snapshot().attackTiles().isEmpty());
        assertFalse(e.snapshot().boss().attack().isEmpty());
        runUntil(() -> d.getState() == DracoState.ATTACKING, 3);
        assertFalse(e.snapshot().attackTiles().isEmpty());
        assertTrue(e.snapshot().warningTiles().isEmpty());
    }

    @Test void vulnerabilityMatchesAttackThatJustFinished() {
        runUntil(() -> d.getState() == DracoState.COOLDOWN, 20);
        e.update(0.05); // status rentan diperbarui pada tick pertama cooldown
        DracoAttack last = d.getCurrentAttack();
        boolean shouldBeVulnerable = last == DracoAttack.FIRE_BREATH || last == DracoAttack.SWOOP;
        assertEquals(shouldBeVulnerable, d.isVulnerable());
    }

    private void remoteBlastNextToBoss() {
        Position boss = d.getPosition();
        Player p = e.player(0);
        p.remoteUnlocked = true;
        e.select(BombType.REMOTE);
        p.position = new Position(boss.x() - 1, boss.y());
        p.invulnerableUntil = Long.MAX_VALUE; // fokus pada boss, bukan pada ledakan sendiri
        e.place();
        e.detonate();
    }

    @Test void explosionDoesNotHurtBossWhileNotVulnerable() {
        assertFalse(d.isVulnerable());
        remoteBlastNextToBoss();
        assertEquals(8, d.getHealth());
    }

    @Test void explosionHurtsBossWhileVulnerable() {
        runUntil(d::isVulnerable, 60);
        int before = d.getHealth();
        remoteBlastNextToBoss();
        assertEquals(before - BombType.REMOTE.damage, d.getHealth());
        assertTrue(e.snapshot().effects().stream().anyMatch(f -> f.kind() == GameSnapshot.FxKind.BOSS_HIT));
    }

    @Test void vulnerableWindowLastsFourSecondsOfCooldown() {
        runUntil(d::isVulnerable, 60);
        for (int i = 0; i < 70; i++) e.update(0.05); // 3,5 detik
        assertTrue(d.isVulnerable());
        for (int i = 0; i < 20; i++) e.update(0.05); // total 4,5 detik
        assertFalse(d.isVulnerable());
    }

    @Test void damageAppliedOncePerExplosionWhenVulnerable() {
        runUntil(d::isVulnerable, 60);
        int before = d.getHealth();
        d.takeBombDamage(BombType.PUMPED);
        assertEquals(before - 2, d.getHealth());
        d.takeBombDamage(BombType.NORMAL);
        assertEquals(before - 3, d.getHealth());
    }

    @Test void entersPhaseTwoAtHalfHealth() {
        d.takeDamage(4);
        e.update(0.05);
        assertEquals(2, d.getPhase());
    }

    @Test void defeatingBossGivesFiveHundred() {
        d.takeDamage(99);
        e.update(0.05);
        assertEquals(5 * 100 + 500, e.snapshot().killScore());
    }

    @Test void neverRepeatsSameAttackBackToBack() {
        DracoAttack prev = null;
        int checked = 0;
        DracoState last = null;
        for (double t = 0; t < 120 && checked < 4 && e.getState() == GameState.PLAYING; t += 0.05) {
            e.update(0.05);
            e.player(0).lives = 3;
            if (d.getState() == DracoState.WARNING && last != DracoState.WARNING) {
                if (prev != null) { assertNotEquals(prev, d.getCurrentAttack()); checked++; }
                prev = d.getCurrentAttack();
            }
            last = d.getState();
        }
        assertTrue(checked >= 1);
    }

    @Test void attackDoesNotBreakBlocks() {
        String before = new String(e.snapshot().terrain()[1]) + new String(e.snapshot().terrain()[5]);
        for (int i = 0; i < 400 && e.getState() == GameState.PLAYING; i++) { e.update(0.05); e.player(0).lives = 3; }
        assertEquals(before, new String(e.snapshot().terrain()[1]) + new String(e.snapshot().terrain()[5]));
    }

    // ---------------------------------------------------------------- musuh biasa

    private GameEngine fresh(String name) throws IOException {
        return engine(java.nio.file.Files.createDirectories(dir.resolve(name)), false);
    }

    @Test void fiveNormalEnemiesWithTwoChasers() throws IOException {
        GameEngine g = fresh("a");
        long normals = g.getEnemyManager().getEnemies().stream().filter(x -> x != g.getEnemyManager().getBoss()).count();
        assertEquals(5, normals);
        assertEquals(2, g.getEnemyManager().getEnemies().stream().filter(x -> x instanceof nangor.core.enemy.ChaseEnemy).count());
    }

    @Test void normalEnemyDiesInOneHitAndScoresOnce() throws IOException {
        GameEngine g = fresh("b");
        Enemy en = g.getEnemyManager().getEnemies().get(0);
        en.takeDamage(1);
        assertFalse(en.isAlive());
        g.update(0.05);
        assertEquals(100, g.snapshot().killScore());
        g.update(0.05);
        assertEquals(100, g.snapshot().killScore(), "tidak boleh dihitung dua kali");
    }

    @Test void enemyContactCostsALifeOnlyOnce() throws IOException {
        GameEngine g = fresh("c");
        Enemy en = g.getEnemyManager().getEnemies().get(0);
        g.player(0).position = en.getPosition();
        g.update(0.01);
        g.update(0.01);
        assertEquals(2, g.snapshot().player1().lives());
        assertNotEquals(en.getPosition(), g.snapshot().player1().pos(), "pemain respawn setelah terkena");
    }

    @Test void patrolEnemiesActuallyMove() throws IOException {
        GameEngine g = fresh("d");
        Position start = g.getEnemyManager().getEnemies().get(0).getPosition();
        g.player(0).lives = 5;
        run(g, 2.0);
        assertNotEquals(start, g.getEnemyManager().getEnemies().get(0).getPosition());
    }

    @Test void routesWorkOnCustomMapsToo() throws IOException {
        java.util.List<String> rows = new java.util.ArrayList<>(ARENA);
        rows.set(8, "#.E.E.E.E.EB.#");
        GameEngine g = new GameEngine(GameConfig.defaults().seed(3));
        assertTrue(g.startGame(false, writeMap(java.nio.file.Files.createDirectories(dir.resolve("e")), rows)));
        g.player(0).lives = 5;
        run(g, 3.0);
        assertEquals(GameState.PLAYING, g.getState());
    }

    @Test void scoreConstantsMatchEnemyClasses() {
        assertEquals(ScoreCalculator.forNormalEnemy(), nangor.core.enemy.PatrolEnemy.SCORE);
        assertEquals(ScoreCalculator.forBoss(false), Draco.SCORE);
    }
}
