
import javax.swing.text.Position;

public abstract  class Enemy {

    private Position position;
    private int hp;
    private double speed;
    private int scoreValue;
    private boolean active = true;

    protected Enemy(Position position, int hp, double speed, int scoreValue, boolean active){
        this.position = position;
        this.hp = hp;
        this.speed = speed;
        this.scoreValue;
    }

    public Position getPosition() { 
        return position; 
    }

    protected void setPosition(Position position) { 
        this.position = position; 
    }

    public int getHealth() { 
        return hp; 
    }

    protected void setHealth(int health) { 
        this.hp = health; 
    }

    public double getSpeed() { 
        return speed; 
    }
    
    public int getScoreValue() { 
        return scoreValue; 
    }
    
    public boolean isActive() { 
        return active; 
    }
    
    protected void setActive(boolean active) { 
        this.active = active; 
    }

    public boolean isAlive() { 
        return active && hp > 0; 
    }


    public void takeDamage(int amount) {
        if (!isAlive()) {
            return;
        }
        hp -= amount;
        if (hp <= 0) {
            hp = 0;
            active = false;
        }
    }

    public void checkContact(PlayerView player) {
        if (player == null || !isAlive() || !player.isAlive()){
            return;
        }

        if (position.equals(player.getPosition())){
            player.loseLife();
        }
    }

    protected boolean tryMove(Direction dir, GameMap map) {
        Position target = position.translate(dir);

        if(map.isWalkable(target)){
            position = target;
            return true;
        }
        return false;
    }

    /**
     * TODO 22 (sedang): melangkah 1 tile MENDEKATI target (versi sederhana: greedy).
     * Dipakai PatrolEnemy (target = titik patrol) dan ChaseEnemy (target = Player).
     *
     * Langkah:
     *   int dx = target.x() - position.x();
     *   int dy = target.y() - position.y();
     *   Kalau dx == 0 && dy == 0 -> return false (sudah sampai).
     *   Tentukan dua arah kandidat: arah horizontal (kalau dx != 0: dx > 0 ? RIGHT : LEFT)
     *   dan arah vertikal (kalau dy != 0: dy > 0 ? DOWN : UP).
     *   Coba dulu arah dari sumbu yang selisihnya LEBIH BESAR (Math.abs), lewat tryMove().
     *   Kalau gagal (terhalang), coba arah satunya. Kalau dua-duanya gagal return false.
     *
     * Keterbatasan: bisa "nyangkut" di tembok. Tidak apa-apa untuk versi pertama.
     * Nanti bisa diganti BFS (lihat MapValidator.canReach sebagai bahan).
     *
     * @param target posisi tujuan
     * @param map map
     * @return true kalau berhasil melangkah
     */
    protected boolean stepToward(Position target, GameMap map) {
       return false;
    }

    public abstract void update();
}