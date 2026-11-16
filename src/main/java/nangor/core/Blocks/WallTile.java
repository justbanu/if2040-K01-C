public class WallTile extends Tile{

    @Override
    public char getSymbol(){
        return '#';
    }

    @Override
    public boolean isWalkable(){
        return false;
    }

    @Override
    public boolean blocksExplosion(){
        return true;
    }
}