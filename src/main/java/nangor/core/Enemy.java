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
        this.scoreValue
    }

    public Position getPosition() { 
        return position; 
    }

    protected void setPosition(Position position) { 
        this.position = position; 
    }

    public int getHealth() { 
        return health; 
    }

    protected void setHealth(int health) { 
        this.health = health; 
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
        return active && health > 0; 
    }

    /**
     * TODO 19 (mudah): kurangi health.
     *   - Kalau musuh sudah tidak hidup, abaikan (return).
     *   - health = health - amount.
     *   - Kalau health <= 0: health = 0 dan active = false.
     * @param amount besar damage
     */
    public void takeDamage(int amount) {
        throw new UnsupportedOperationException("TODO 19");
    }

    /**
     * TODO 20 (mudah): kontak dengan Player.
     * Kalau musuh hidup, player hidup, dan posisi musuh == posisi player -> player.loseLife().
     * @param player Player yang dicek
     */
    public void checkContact(PlayerView player) {
        throw new UnsupportedOperationException("TODO 20");
    }

    /**
     * TODO 21 (mudah): geser 1 tile ke arah dir kalau bisa.
     *   Position target = position.translate(dir);
     *   Kalau map.isWalkable(target) -> position = target, return true. Kalau tidak -> return false.
     * @param dir arah
     * @param map map
     * @return true kalau berhasil pindah
     */
    protected boolean tryMove(Direction dir, GameMap map) {
        throw new UnsupportedOperationException("TODO 21");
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
        throw new UnsupportedOperationException("TODO 22");
    }

    public abstract void update();
}