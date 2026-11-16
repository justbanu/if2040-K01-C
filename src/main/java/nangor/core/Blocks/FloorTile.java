public class FloorTile extends  Tile {
    
    @Override
    public char getSymbol(){
        return '.';
    }

    @Override
    public boolean isWalkable(){
        return true;
    }

    @Override
    public boolean blocksExplosion(){
        return false;
    }
}