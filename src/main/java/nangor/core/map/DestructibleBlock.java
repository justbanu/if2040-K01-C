package nangor.core.map;

import nangor.core.BombType;

//belum ada implementasi powerup
public class DestructibleBlock extends Tile {

    private boolean destroyed = false;

    @Override
    public char getSymbol() {
        if (destroyed) {
            return '.';
        }
        return 'D';
    }

    @Override
    public boolean isWalkable() {
        return destroyed; // hanya bisa dilewati setelah hancur
    }

    @Override
    public boolean blocksExplosion() {
        return !destroyed; // menghentikan ledakan selama masih ada
    }

    @Override
    public void onExplosion(BombType type) {
        destroy(); 
    }

    protected void destroy() {
        destroyed = true;
    }
}
