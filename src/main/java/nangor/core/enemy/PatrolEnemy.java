package nangor.core.enemy;

import nangor.core.Player;
import nangor.core.Position;
import nangor.core.map.MapDefinition;

import java.util.List;


public class PatrolEnemy extends Enemy {

    public static final int SCORE = 100;
    public static final double SPEED = 2.0; 

    private final List<Position> route;  // titik-titik rute, co: [(9,3), (7,3)]
    private int targetIndex = 0;         // nomor titik rute yang sedang dituju
    private double timer = 0.0;          // waktu terkumpul sejak langkah terakhir

    /**
     * @param spawn posisi awal
     * @param route titik-titik patrol (minimal 2), semua harus walkable
     */
    public PatrolEnemy(Position spawn, List<Position> route) {
        super(spawn, 1, SPEED, SCORE);
        this.route = List.copyOf(route);
    }

    protected List<Position> getRoute() { return route; }

    protected double getTimer() { return timer; }

    protected void setTimer(double timer) { this.timer = timer; }

    /** Satu langkah patrol: kalau sudah sampai di titik tujuan, ganti ke titik berikutnya. */
    protected void patrolStep(MapDefinition map) {
        if (getPosition().equals(route.get(targetIndex))) {
            // % route.size() membuat nomor kembali ke 0 setelah titik terakhir (berputar).
            targetIndex = (targetIndex + 1) % route.size();
        }
        stepToward(route.get(targetIndex), map);
    }

    @Override
    public void update(double dt, MapDefinition map, List<Player> players) {
        if (!isAlive()) {
            return;
        }

        // Kecepatan 2 tile/detik = 1 langkah tiap 0.5 detik.
        timer += dt;
        double interval = 1.0 / getSpeed();
        while (timer >= interval) {
            patrolStep(map);
            timer -= interval;
        }

        checkContact(players);
    }
}
