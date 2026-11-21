package nangor.core.enemy;

import nangor.core.Player;
import nangor.core.Position;
import nangor.core.map.MapDefinition;

import java.util.List;

/**
 * Normal Enemy tipe chase (spek F05.2). Dua kondisi:
 * PATROL: Player lebih jauh dari 3 tile -> berjalan seperti PatrolEnemy.
 * CHASE : Player dalam jarak 3 tile -> kejar Player.
 * Kalau Player menjauh lagi -> kembali PATROL (jalan ke titik rute lagi).
 */
public class ChaseEnemy extends PatrolEnemy {

    public static final int DETECTION_RANGE = 3;

    private boolean chasing = false;

    public ChaseEnemy(Position spawn, List<Position> route) {
        super(spawn, route);
    }

    public boolean isChasing() { return chasing; }

    @Override
    public void update(double dt, MapDefinition map, Player player) {
        if (!isAlive()) {
            return;
        }
        // Tembok tidak dihitung: Player di balik tembok yang jaraknya 2 tile tetap terdeteksi.
        int distance = getPosition().manhattan(player.getPosition());
        chasing = player.isAlive() && distance <= DETECTION_RANGE;

        if (!chasing) {
            super.update(dt, map, player); // perilaku patrol biasa dari PatrolEnemy
            return;
        }

        // Mode CHASE: sama seperti patrol, tapi tujuannya posisi Player.
        setTimer(getTimer() + dt);
        double interval = 1.0 / getSpeed();
        while (getTimer() >= interval) {
            stepToward(player.getPosition(), map);
            setTimer(getTimer() - interval);
        }
        checkContact(player);
    }
}
