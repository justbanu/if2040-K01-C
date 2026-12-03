package nangor.core.map;

/**
 * Tembok '#' (Indestructible Block): tidak bisa dihancurkan, tidak bisa dilewati,
 * dan menghentikan ledakan.
 */
public class WallTile extends Tile {

    @Override
    public char getSymbol() {
        return '#';
    }

    @Override
    public boolean isWalkable() {
        return false;
    }

    @Override
    public boolean blocksExplosion() {
        return true;
    }
}
