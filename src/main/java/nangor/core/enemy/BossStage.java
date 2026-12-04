package nangor.core.enemy;

import java.util.HashSet;
import java.util.Set;
import nangor.core.entity.Player;
import nangor.core.map.Position;

/** State pattern: setiap tahap boss memutuskan sendiri kapan dan ke mana berpindah. */
abstract class BossStage {
    static final long WARNING_MILLIS = 1000;
    static final long COOLDOWN_MILLIS = 5000;
    static final long VULNERABLE_MILLIS = 4000;

    enum Name { WAITING, WARNING, ACTIVE, COOLDOWN }

    abstract Name name();

    abstract void update(Draco boss, long now);

    boolean vulnerable(long now) { return false; }

    Set<Position> warningTiles() { return Set.of(); }

    Set<Position> attackTiles() { return Set.of(); }

    void strike(Draco boss) { }

    /** Menunggu player memasuki arena. */
    static final class Waiting extends BossStage {
        @Override Name name() { return Name.WAITING; }

        @Override void update(Draco boss, long now) {
            BossContext context = boss.context();
            if (context.players().stream().anyMatch(p -> p.alive() && context.inArena(p.position()))) {
                boss.beginAttack(now);
            }
        }
    }

    static final class Warning extends BossStage {
        private final Attack attack;
        private final long until;

        Warning(Attack attack, long now) {
            this.attack = attack;
            this.until = now + WARNING_MILLIS;
        }

        @Override Name name() { return Name.WARNING; }
        @Override Set<Position> warningTiles() { return attack.area(); }

        @Override void update(Draco boss, long now) {
            if (now >= until) {
                Active active = new Active(attack, now);
                boss.enter(active);
                active.update(boss, now);
            }
        }
    }

    static final class Active extends BossStage {
        private final Attack attack;
        private final long start;
        private final Set<Long> hitPlayers = new HashSet<>();
        private int steps;

        Active(Attack attack, long now) {
            this.attack = attack;
            this.start = now;
        }

        @Override Name name() { return Name.ACTIVE; }
        @Override Set<Position> attackTiles() { return attack.area(); }

        @Override void update(Draco boss, long now) {
            boolean finished = now >= start + attack.duration();
            if (attack.pattern().charges()) {
                int reached = finished ? attack.path().size()
                        : (int) ((now - start) * attack.path().size() / attack.duration());
                charge(boss, reached);
            }
            if (finished) {
                boss.enter(new Cooldown(now, attack.pattern().opensVulnerability()));
            } else {
                strike(boss);
            }
        }

        @Override void strike(Draco boss) {
            if (attack.pattern().charges()) {
                return;
            }
            for (Player player : boss.context().players()) {
                if (attack.area().contains(player.position())) {
                    hit(boss, player);
                }
            }
        }

        private void charge(Draco boss, int reached) {
            BossContext context = boss.context();
            while (steps < reached) {
                Position next = attack.path().get(steps++);
                if (!context.bossCanEnter(next, boss)) {
                    steps = attack.path().size();
                    return;
                }
                Player player = context.playerAt(next);
                if (player != null) {
                    hit(boss, player);
                }
                // Player yang kebal tetap menjadi penghalang.
                if (context.playerAt(next) != null) {
                    steps = attack.path().size();
                    return;
                }
                boss.moveTo(next);
            }
        }

        private void hit(Draco boss, Player player) {
            if (!hitPlayers.contains(player.id()) && boss.context().hurt(player)) {
                hitPlayers.add(player.id());
            }
        }
    }

    static final class Cooldown extends BossStage {
        private final long until;
        private final long vulnerableUntil;

        Cooldown(long now, boolean opensVulnerability) {
            this.until = now + COOLDOWN_MILLIS;
            this.vulnerableUntil = opensVulnerability ? now + VULNERABLE_MILLIS : now;
        }

        @Override Name name() { return Name.COOLDOWN; }
        @Override boolean vulnerable(long now) { return now < vulnerableUntil; }

        @Override void update(Draco boss, long now) {
            if (now >= until) {
                boss.beginAttack(now);
            }
        }
    }
}
