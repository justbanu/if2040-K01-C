package nangor.core.enemy;

import nangor.core.BombType;
import nangor.core.Direction;
import nangor.core.Player;
import nangor.core.Position;
import nangor.core.map.MapDefinition;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;


public class Draco extends Enemy {

    /** Statblock Draco */
    public static final int MAX_HEALTH = 8;
    public static final int SCORE = 500;
    public static final double WARNING_TIME = 1.0;
    public static final double COOLDOWN_TIME = 5.0;
    public static final double VULNERABLE_TIME = 4.0;

    private static final Random RANDOM = new Random(); // ngacak serangan Draco

    private int phase = 1;
    private DracoState state = DracoState.IDLE;
    private double stateTimer = 0.0;                  // lama berada di state sekarang (detik)
    private DracoAttack currentAttack = null;
    private DracoAttack lastAttack = null;
    private final List<Position> attackTiles = new ArrayList<>(); // dikunci pas warning serangan, dipakai pas attacking
    private boolean vulnerable = false;
    private final Set<Player> hitPlayers = new HashSet<>(); // 1 serangan maksimal 1 damage per Player

    public Draco(Position spawn) {
        super(spawn, MAX_HEALTH, 0.0, SCORE);
    }

    public int getPhase() { return phase; }
    public DracoState getState() { return state; }
    public boolean isVulnerable() { return vulnerable; }
    public DracoAttack getCurrentAttack() { return currentAttack; }
    public List<Position> getAttackTiles() { return List.copyOf(attackTiles); } // Warning tile serangan

    /** Arah dominan dari Draco menuju target  */
    private Direction directionToward(Position target) {
        int dx = target.x() - getPosition().x();
        int dy = target.y() - getPosition().y();
        if (Math.abs(dx) >= Math.abs(dy)) return dx >= 0 ? Direction.RIGHT : Direction.LEFT;
        return dy >= 0 ? Direction.DOWN : Direction.UP;
    }

    @Override
    public void update(double dt, MapDefinition map, List<Player> players) {
        if (!isAlive()) {
            return;
        }

        switch (state) {
            case IDLE -> {
                // Co-op: serangan diarahkan ke Player hidup terdekat.
                Player target = nearestAlive(players);
                if (target != null) {
                    updateIdle(map, target);
                }
            }
            case WARNING -> updateWarning(dt);
            case ATTACKING -> updateAttacking(dt, players);
            case COOLDOWN -> updateCooldown(dt);
        }

        checkContact(players); // contact damage
        updatePhase();
    }

    /** pilih serangan, kunci tile-nya, lalu mulai WARNING. */
    private void updateIdle(MapDefinition map, Player player) {
        currentAttack = chooseAttack(map, player);
        if (currentAttack == null) {
            return; // belum ada serangan yang bisa dipakai, coba lagi tick berikutnya
        }
        planAttack(currentAttack, map, player); // arah & target dikunci
        changeState(DracoState.WARNING);
    }

    /** WARNING (tile ditampilkan '!'). */
    private void updateWarning(double dt) {
        stateTimer += dt;
        if (stateTimer >= WARNING_TIME) {
            hitPlayers.clear();
            changeState(DracoState.ATTACKING);
        }
    }

    /** ATTACKING: tiap Player di area serangan kehilangan 1 nyawa (maksimal sekali per serangan). */
    private void updateAttacking(double dt, List<Player> players) {
        stateTimer += dt;

        for (Player player : players) {
            if (!hitPlayers.contains(player) && player.isAlive() && attackTiles.contains(player.getPosition())) {
                player.takeDamage();
                hitPlayers.add(player);
            }
        }

        if (stateTimer >= attackDuration(currentAttack)) {
            if (currentAttack == DracoAttack.SWOOP && !attackTiles.isEmpty()) {
                setPosition(attackTiles.get(attackTiles.size() - 1)); // mendarat di ujung terjangan
            }
            lastAttack = currentAttack;
            attackTiles.clear();
            changeState(DracoState.COOLDOWN);
        }
    }

    /** COOLDOWN: 5 detik istirahat; 4 detik pertama rentan kalau serangan tadi FIRE_BREATH/SWOOP. */
    private void updateCooldown(double dt) {
        stateTimer += dt;
        vulnerable = makesVulnerable(lastAttack) && stateTimer < VULNERABLE_TIME;

        if (stateTimer >= COOLDOWN_TIME) {
            vulnerable = false;
            changeState(DracoState.IDLE);
        }
    }

    private void changeState(DracoState next) {
        state = next;
        stateTimer = 0;
    }


    /** Pilih serangan acak dari yang bisa dipakai, tidak sama dengan serangan sebelumnya. */
    private DracoAttack chooseAttack(MapDefinition map, Player player) {
        List<DracoAttack> options = new ArrayList<>();
        for (DracoAttack a : DracoAttack.values()) {
            if (canUse(a, map, player)) {
                options.add(a);
            }
        }

        // serangan yang sama tidak dipilih 2x berturut-turut, KECUALI tidak ada pilihan lain.
        if (options.size() > 1) {
            options.remove(lastAttack);
        }
        if (options.isEmpty()) {
            return null;
        }
        return options.get(RANDOM.nextInt(options.size()));
    }

    // cek apakah serangan x bisa dipakai
    private boolean canUse(DracoAttack a, MapDefinition map, Player player) {
        Position me = getPosition();
        Position target = player.getPosition();

        return switch (a) {
            case FIRE_BREATH, WING_GUST -> player.isAlive();
            case SWOOP -> {
                // Hanya kalau Player sebaris atau sekolom dengan Draco (dan tidak di tile yang sama).
                boolean aligned = me.x() == target.x() || me.y() == target.y();
                yield player.isAlive() && aligned && !me.equals(target);
            }
            case BITE -> {
                // Hanya kalau Player ada di jangkauan gigitan di depan Draco.
                Direction d = directionToward(target);
                yield player.isAlive() && map.tilesInLine(me, d, biteRange()).contains(target);
            }
        };
    }

    /** Hitung dan KUNCI tile yang akan terkena serangan x */
    private void planAttack(DracoAttack a, MapDefinition map, Player player) {
        attackTiles.clear();
        Position me = getPosition();
        Direction d = directionToward(player.getPosition());

        switch (a) {
            case FIRE_BREATH ->
                // Garis lurus sampai terhalang block
                attackTiles.addAll(map.tilesInLine(me, d, 100));
            case BITE ->
                attackTiles.addAll(map.tilesInLine(me, d, biteRange()));
            case SWOOP -> {
                // Sampai posisi Player saat WARNING mulai, berhenti kalau terhalang.
                int distance = me.manhattan(player.getPosition());
                attackTiles.addAll(map.tilesInLine(me, d, distance));
            }
            case WING_GUST -> {
                // Kotak di sekeliling Draco: radius 1 = 8 tile, radius 2 = 24 tile.
                int radius = (phase == 1) ? 1 : 2;
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dx = -radius; dx <= radius; dx++) {
                        if (dx == 0 && dy == 0) {
                            continue; // tile Draco sendiri tidak ikut
                        }
                        Position p = new Position(me.x() + dx, me.y() + dy);
                        if (map.inBounds(p)) {
                            attackTiles.add(p);
                        }
                    }
                }
            }
        }
    }

    private int biteRange() {
        return (phase == 1) ? 1 : 2;
    }

    private double attackDuration(DracoAttack a) {
        return switch (a) {
            case FIRE_BREATH, SWOOP -> (phase == 1) ? 1.0 : 0.5;
            case BITE -> 0.75;
            case WING_GUST -> 1.0;
        };
    }

    /** Hanya FIRE_BREATH dan SWOOP yang membuat Draco rentan. `a == null` = belum pernah menyerang. */
    private boolean makesVulnerable(DracoAttack a) {
        return a == DracoAttack.FIRE_BREATH || a == DracoAttack.SWOOP;
    }

    /** Dipanggil EnemyManager saat ledakan mengenai Draco. Hanya berefek saat rentan. */
    public void takeBombDamage(BombType type) {
        if (!vulnerable) {
            return; // kebal
        }
        int damage = (type == BombType.PUMPED) ? 2 : 1;
        takeDamage(damage);
        updatePhase();
    }

    // Masuk fase 2 saat health <= setengah
    private void updatePhase() {
        if (phase == 1 && getHealth() <= MAX_HEALTH / 2) {
            phase = 2;
        }
    }
}
