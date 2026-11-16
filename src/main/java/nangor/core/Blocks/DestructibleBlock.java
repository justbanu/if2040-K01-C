public class DestructibleBlock extends Tile{
    
    private boolean destroyed = false;

    protected  void destroy(){
        destroyed = true;
    }

    @Override
    public char getSymbol(){
        return destroyed ? '.' : 'D'; 
    }

    @Override
    public boolean isWalkable(){
        return destroyed;
    }

    @Override
    public boolean blocksExplosion(){
        return !destroyed;
    }

    @Override
    public void onExplosion(BombType type){
        destroy();
    }
}