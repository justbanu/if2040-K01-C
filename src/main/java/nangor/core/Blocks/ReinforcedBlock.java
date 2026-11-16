public class ReinforcedBlock extends DestructibleBlock{
    
    @Override
    public char getSymbol(){
        return isWalkable() ? '.' : 'R';
    }

    @Override
    public void onExplosion(BombType type){
        if (type == BombType.pumped){
            destroy();
        }
    }

}